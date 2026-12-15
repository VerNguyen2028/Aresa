"""Isolated subprocess sandbox for untrusted CV parsing (PDF/DOCX) and quantitative Python analysis."""

from __future__ import annotations

import ast
import json
import os
import resource
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import Any

from app.config import Settings

ALLOWED_ANALYSIS_IMPORTS = {
    "math",
    "statistics",
    "re",
    "json",
    "collections",
    "datetime",
    "difflib",
}

FORBIDDEN_BUILTINS = {
    "open",
    "eval",
    "exec",
    "compile",
    "__import__",
    "getattr",
    "setattr",
    "delattr",
    "globals",
    "locals",
    "vars",
    "dir",
    "breakpoint",
    "input",
    "memoryview",
    "type",
}

_CV_EXTRACTOR_SCRIPT = r"""
import io
import json
import sys
import zipfile
from pathlib import Path
import defusedxml.ElementTree as ET
from pypdf import PdfReader

MAX_PDF_PAGES = 30
MAX_DOCX_UNCOMPRESSED_BYTES = 15 * 1024 * 1024
MAX_DOCX_ENTRIES = 2000

def extract_pdf(raw: bytes) -> str:
    reader = PdfReader(io.BytesIO(raw), strict=False)
    pages = []
    for page in reader.pages[:MAX_PDF_PAGES]:
        text = page.extract_text() or ""
        if text.strip():
            pages.append(text.strip())
    return "\n\n".join(pages)

def extract_docx(raw: bytes) -> str:
    with zipfile.ZipFile(io.BytesIO(raw), "r") as zf:
        infos = zf.infolist()
        if len(infos) > MAX_DOCX_ENTRIES:
            raise ValueError("DOCX exceeds maximum entry count")
        total_size = sum(max(0, info.file_size) for info in infos)
        if total_size > MAX_DOCX_UNCOMPRESSED_BYTES:
            raise ValueError("DOCX uncompressed size exceeds safety limit")
        if "word/document.xml" not in zf.namelist():
            raise ValueError("DOCX missing word/document.xml")
        xml_bytes = zf.read("word/document.xml")
    root = ET.fromstring(xml_bytes)
    paragraphs = []
    for elem in root.iter():
        tag = elem.tag.split("}")[-1]
        if tag == "p":
            texts = [child.text for child in elem.iter() if child.tag.split("}")[-1] == "t" and child.text]
            if texts:
                paragraphs.append("".join(texts))
    return "\n".join(paragraphs)

def main() -> None:
    file_path = Path(sys.argv[1])
    kind = sys.argv[2]
    max_chars = int(sys.argv[3])
    raw = file_path.read_bytes()
    if kind == "pdf":
        text = extract_pdf(raw)
    elif kind == "docx":
        text = extract_docx(raw)
    else:
        raise ValueError(f"Unsupported file type: {kind}")
    text = text.strip()[:max_chars]
    sys.stdout.write(json.dumps({"ok": True, "text": text}, ensure_ascii=False))

if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        sys.stdout.write(json.dumps({"ok": False, "error": str(exc)}, ensure_ascii=False))
        sys.exit(1)
"""

_PYTHON_ANALYSIS_SCRIPT = r"""
import collections
import datetime
import difflib
import json
import math
import re
import statistics
import sys

ALLOWED_MODULES = {
    "math": math,
    "statistics": statistics,
    "re": re,
    "json": json,
    "collections": collections,
    "datetime": datetime,
    "difflib": difflib,
}

def safe_import(name, globals=None, locals=None, fromlist=(), level=0):
    if name in ALLOWED_MODULES:
        return ALLOWED_MODULES[name]
    raise ImportError(f"Module '{name}' is not allowed in sandbox")

SAFE_BUILTINS = {
    "__import__": safe_import,
    "abs": abs,
    "all": all,
    "any": any,
    "bool": bool,
    "dict": dict,
    "enumerate": enumerate,
    "filter": filter,
    "float": float,
    "int": int,
    "len": len,
    "list": list,
    "map": map,
    "max": max,
    "min": min,
    "pow": pow,
    "range": range,
    "round": round,
    "set": set,
    "sorted": sorted,
    "str": str,
    "sum": sum,
    "tuple": tuple,
    "zip": zip,
}

def main() -> None:
    payload = json.loads(sys.stdin.read())
    code = payload["code"]
    data = payload.get("data", {})
    max_output = int(payload.get("max_output", 65536))
    ns = {"__builtins__": SAFE_BUILTINS, "data": data, "result": None}
    exec(compile(code, "<sandbox>", "exec"), ns, ns)
    out = json.dumps({"ok": True, "result": ns.get("result")}, ensure_ascii=False, default=str)
    if len(out.encode("utf-8")) > max_output:
        raise ValueError("Sandbox output exceeds size budget")
    sys.stdout.write(out)

if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        sys.stdout.write(json.dumps({"ok": False, "error": str(exc)}, ensure_ascii=False))
        sys.exit(1)
"""


class SandboxError(ValueError):
    """Raised when sandbox validation, parsing, or execution fails."""


class _AstSafetyVisitor(ast.NodeVisitor):
    """Strict AST validator allowing safe computation while rejecting OS/network/escape primitives."""

    def visit_Import(self, node: ast.Import) -> None:
        for alias in node.names:
            root = alias.name.split(".", 1)[0]
            if root not in ALLOWED_ANALYSIS_IMPORTS:
                raise SandboxError(f"Import '{alias.name}' bị cấm trong Sandbox.")
        self.generic_visit(node)

    def visit_ImportFrom(self, node: ast.ImportFrom) -> None:
        module = (node.module or "").split(".", 1)[0]
        if node.level != 0 or module not in ALLOWED_ANALYSIS_IMPORTS:
            raise SandboxError(f"Import từ '{node.module}' bị cấm trong Sandbox.")
        self.generic_visit(node)

    def visit_Attribute(self, node: ast.Attribute) -> None:
        if node.attr.startswith("_"):
            raise SandboxError(f"Truy cập thuộc tính nội bộ '{node.attr}' bị cấm trong Sandbox.")
        self.generic_visit(node)

    def visit_Name(self, node: ast.Name) -> None:
        if node.id in FORBIDDEN_BUILTINS or node.id.startswith("__"):
            raise SandboxError(f"Định danh '{node.id}' bị cấm trong Sandbox.")
        self.generic_visit(node)

    def visit_AsyncFunctionDef(self, node: ast.AsyncFunctionDef) -> None:
        raise SandboxError("Async function không được phép trong Sandbox.")

    def visit_Global(self, node: ast.Global) -> None:
        raise SandboxError("Từ khóa global không được phép trong Sandbox.")

    def visit_Nonlocal(self, node: ast.Nonlocal) -> None:
        raise SandboxError("Từ khóa nonlocal không được phép trong Sandbox.")


class IsolatedSandboxRunner:
    """Executes untrusted file extraction and Python calculations in stripped, resource-bounded subprocesses."""

    def __init__(self, settings: Settings):
        self.timeout = settings.sandbox_timeout_seconds
        self.max_memory_mb = settings.sandbox_max_memory_mb
        self.max_output_bytes = settings.sandbox_max_output_bytes
        self.max_cv_bytes = settings.max_cv_bytes

    @staticmethod
    def validate_python_ast(code: str) -> None:
        if not code or not code.strip():
            raise SandboxError("Mã phân tích không được để trống.")
        if len(code) > 8000:
            raise SandboxError("Mã phân tích vượt quá 8000 ký tự.")
        try:
            tree = ast.parse(code, mode="exec")
        except SyntaxError as exc:
            raise SandboxError(f"Lỗi cú pháp Python: {exc.msg}") from exc
        _AstSafetyVisitor().visit(tree)

    def _make_preexec(self) -> Any:
        cpu_secs = max(2, int(round(self.timeout)))
        # Keep address space high enough for Python + shared libs while capping runaway allocations
        mem_bytes = max(512, self.max_memory_mb) * 1024 * 1024
        fsize_bytes = 16 * 1024 * 1024

        def _apply_limits() -> None:
            for limit_type, value in (
                (resource.RLIMIT_CPU, (cpu_secs, cpu_secs)),
                (resource.RLIMIT_FSIZE, (fsize_bytes, fsize_bytes)),
                (resource.RLIMIT_AS, (mem_bytes, mem_bytes)),
            ):
                try:
                    resource.setrlimit(limit_type, value)
                except (ValueError, OSError):
                    pass

        return _apply_limits

    @staticmethod
    def _clean_env(tmpdir: str) -> dict[str, str]:
        return {
            "PATH": "/usr/local/bin:/usr/bin:/bin",
            "HOME": tmpdir,
            "TMPDIR": tmpdir,
            "PYTHONDONTWRITEBYTECODE": "1",
            "PYTHONNOUSERSITE": "1",
            "LANG": "C.UTF-8",
        }

    def extract_cv_text_sandboxed(self, file_bytes: bytes, filename: str) -> str:
        if not file_bytes:
            raise SandboxError("Tệp CV rỗng.")
        if len(file_bytes) > self.max_cv_bytes:
            raise SandboxError("Tệp CV vượt quá dung lượng tối đa 5 MB.")

        lower_name = filename.strip().lower()
        if lower_name.endswith(".pdf"):
            if not file_bytes.lstrip().startswith(b"%PDF-"):
                raise SandboxError("Nội dung tệp không đúng định dạng PDF.")
            kind = "pdf"
        elif lower_name.endswith(".docx"):
            if not file_bytes.startswith(b"PK\x03\x04"):
                raise SandboxError("Nội dung tệp không đúng định dạng DOCX.")
            kind = "docx"
        else:
            raise SandboxError("Chỉ hỗ trợ tệp CV định dạng .pdf hoặc .docx.")

        with tempfile.TemporaryDirectory(prefix="aresa_sbx_") as tmpdir:
            os.chmod(tmpdir, 0o700)
            cv_path = Path(tmpdir) / f"candidate_cv.{kind}"
            cv_path.write_bytes(file_bytes)
            script_path = Path(tmpdir) / "extract.py"
            script_path.write_text(_CV_EXTRACTOR_SCRIPT, encoding="utf-8")

            try:
                proc = subprocess.run(
                    [sys.executable, str(script_path), str(cv_path), kind, str(self.max_output_bytes)],
                    cwd=tmpdir,
                    env=self._clean_env(tmpdir),
                    capture_output=True,
                    text=True,
                    timeout=self.timeout,
                    preexec_fn=self._make_preexec(),
                )
            except subprocess.TimeoutExpired as exc:
                raise SandboxError("Quá thời gian xử lý tệp CV trong Sandbox.") from exc

            try:
                payload = json.loads((proc.stdout or "").strip() or "{}")
            except json.JSONDecodeError as exc:
                raise SandboxError("Sandbox trả về dữ liệu không hợp lệ khi đọc CV.") from exc

            if proc.returncode != 0 or not payload.get("ok"):
                raise SandboxError(payload.get("error") or "Không thể bóc tách nội dung tệp CV.")

            text = str(payload.get("text") or "").strip()
            if not text:
                raise SandboxError("Không tìm thấy văn bản đọc được trong tệp CV (tệp có thể là ảnh scan).")
            return text

    def run_python_analysis_sandboxed(self, code: str, input_data: dict[str, Any] | None = None) -> dict[str, Any]:
        self.validate_python_ast(code)
        stdin_payload = json.dumps(
            {"code": code, "data": input_data or {}, "max_output": self.max_output_bytes},
            ensure_ascii=False,
        )

        with tempfile.TemporaryDirectory(prefix="aresa_sbx_calc_") as tmpdir:
            os.chmod(tmpdir, 0o700)
            script_path = Path(tmpdir) / "analyze.py"
            script_path.write_text(_PYTHON_ANALYSIS_SCRIPT, encoding="utf-8")

            try:
                proc = subprocess.run(
                    [sys.executable, str(script_path)],
                    input=stdin_payload,
                    cwd=tmpdir,
                    env=self._clean_env(tmpdir),
                    capture_output=True,
                    text=True,
                    timeout=self.timeout,
                    preexec_fn=self._make_preexec(),
                )
            except subprocess.TimeoutExpired as exc:
                raise SandboxError("Mã phân tích vượt quá thời gian cho phép trong Sandbox.") from exc

            try:
                payload = json.loads((proc.stdout or "").strip() or "{}")
            except json.JSONDecodeError as exc:
                raise SandboxError("Sandbox trả về dữ liệu không hợp lệ.") from exc

            if proc.returncode != 0 or not payload.get("ok"):
                raise SandboxError(payload.get("error") or "Lỗi thực thi mã phân tích trong Sandbox.")
            return {"result": payload.get("result")}
