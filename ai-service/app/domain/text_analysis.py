"""Deterministic NLP, Vietnamese accent normalization, TF-IDF/BM25 similarity, and CV/Profile rubrics."""

from __future__ import annotations

import math
import re
import unicodedata
from collections import Counter
from datetime import date

from app.domain.models import (
    CvEvaluation,
    CvJobMatch,
    CvSectionScores,
    JobItem,
    ProfileEvaluation,
    ProfileSectionBreakdown,
    ProfileSnapshot,
)

# Canonical skill aliases -> display name
CANONICAL_SKILLS: dict[str, str] = {
    "python": "Python",
    "java": "Java",
    "spring boot": "Spring Boot",
    "springboot": "Spring Boot",
    "spring": "Spring",
    "fastapi": "FastAPI",
    "django": "Django",
    "flask": "Flask",
    "golang": "Go",
    "go": "Go",
    "c++": "C++",
    "cpp": "C++",
    "c#": "C#",
    "csharp": "C#",
    ".net": ".NET",
    "dotnet": ".NET",
    "javascript": "JavaScript",
    "js": "JavaScript",
    "typescript": "TypeScript",
    "ts": "TypeScript",
    "react": "React",
    "reactjs": "React",
    "next.js": "Next.js",
    "nextjs": "Next.js",
    "node.js": "Node.js",
    "nodejs": "Node.js",
    "vue": "Vue.js",
    "angular": "Angular",
    "postgresql": "PostgreSQL",
    "postgres": "PostgreSQL",
    "mysql": "MySQL",
    "mongodb": "MongoDB",
    "redis": "Redis",
    "rabbitmq": "RabbitMQ",
    "kafka": "Kafka",
    "docker": "Docker",
    "kubernetes": "Kubernetes",
    "k8s": "Kubernetes",
    "aws": "AWS",
    "azure": "Azure",
    "gcp": "GCP",
    "sql": "SQL",
    "git": "Git",
    "oop": "OOP",
    "microservices": "Microservices",
    "rest api": "REST API",
    "restful": "REST API",
    "graphql": "GraphQL",
    "grpc": "gRPC",
    "machine learning": "Machine Learning",
    "deep learning": "Deep Learning",
    "pytorch": "PyTorch",
    "tensorflow": "TensorFlow",
    "llm": "LLM",
    "rag": "RAG",
    "nlp": "NLP",
    "ci/cd": "CI/CD",
    "cicd": "CI/CD",
    "linux": "Linux",
    "html": "HTML",
    "css": "CSS",
    "tailwind": "Tailwind CSS",
    "figma": "Figma",
    "agile": "Agile/Scrum",
    "scrum": "Agile/Scrum",
    "qa": "QA/Testing",
    "pytest": "Pytest",
    "playwright": "Playwright",
    "junit": "JUnit",
    "lancedb": "LanceDB",
    "elasticsearch": "Elasticsearch",
    "terraform": "Terraform",
    "data analysis": "Data Analysis",
    "power bi": "Power BI",
    "excel": "Excel",
}

TECH_SHORT_TOKENS = {"go", "ts", "js", "c#", "c++", "qa", "ai"}

ACTION_VERBS = {
    "built", "designed", "implemented", "developed", "architected", "optimized",
    "reduced", "increased", "improved", "led", "managed", "deployed", "automated",
    "launched", "integrated", "migrated", "refactored", "delivered", "scaled",
    "xay dung", "thiet ke", "trien khai", "toi uu", "phat trien", "quan ly",
    "dan dat", "tich hop", "tu dong hoa", "cai thien", "giam", "tang", "van hanh",
}

SECTION_PATTERNS: dict[str, tuple[str, ...]] = {
    "contact": (r"@", r"\b(phone|dien thoai|sdt|github|linkedin|email)\b"),
    "summary": (r"\b(summary|objective|muc tieu|gioi thieu|tom tat|about)\b",),
    "experience": (r"\b(experience|work history|kinh nghiem|cong viec|du an|projects?)\b",),
    "skills": (r"\b(skills?|ky nang|chuyen mon|tech stack|cong nghe)\b",),
    "education": (r"\b(education|hoc van|dai hoc|university|college|bang cap|degree)\b",),
}

STOPWORDS = {
    "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
    "have", "has", "will", "your", "our", "you", "can", "into", "about", "using",
    "va", "cua", "cho", "voi", "cac", "nhung", "mot", "duoc", "trong", "khi",
    "lam", "viec", "cong", "ty", "ung", "vien", "kinh", "nghiem", "yeu", "cau",
    "mo", "ta", "tai", "theo", "den", "tu", "tren", "la", "co", "khong",
}


def strip_vietnamese_accents(text: str) -> str:
    """Normalize Vietnamese characters (including đ/Đ) into ASCII lowercase-friendly text."""
    if not text:
        return ""
    replaced = text.replace("đ", "d").replace("Đ", "D")
    normalized = unicodedata.normalize("NFD", replaced)
    return "".join(ch for ch in normalized if unicodedata.category(ch) != "Mn")


def normalize_for_matching(text: str) -> str:
    """Lowercase, strip Vietnamese accents, and collapse extra whitespace while keeping tech symbols."""
    ascii_text = strip_vietnamese_accents(text).lower()
    ascii_text = re.sub(r"\s+", " ", ascii_text).strip()
    return ascii_text


def tokenize_terms(text: str) -> list[str]:
    """Tokenize normalized text keeping technical tokens like c++, c#, .net, node.js."""
    norm = normalize_for_matching(text)
    raw_tokens = re.findall(r"[a-z0-9][a-z0-9+#._/-]*", norm)
    tokens: list[str] = []
    for tok in raw_tokens:
        cleaned = tok.strip(".,;:()[]{}/-")
        if not cleaned:
            continue
        if len(cleaned) == 1 and cleaned not in {"c", "r"}:
            continue
        if cleaned in STOPWORDS:
            continue
        tokens.append(cleaned)
    return tokens


def _contains_skill(norm_text: str, skill_key: str) -> bool:
    escaped = re.escape(skill_key)
    if skill_key in {"c++", "c#", ".net"}:
        pattern = rf"(?<![a-z0-9]){escaped}(?![a-z0-9])"
    elif skill_key in TECH_SHORT_TOKENS:
        pattern = rf"\b{escaped}\b"
    else:
        pattern = rf"(?<![a-z0-9]){escaped}(?![a-z0-9])"
    return bool(re.search(pattern, norm_text))


def extract_skills(text: str, extra_candidates: list[str] | None = None) -> list[str]:
    """Extract canonical skills present in text, plus optional job-specific skill candidates."""
    norm = normalize_for_matching(text)
    found: dict[str, str] = {}
    for alias, canonical in CANONICAL_SKILLS.items():
        if _contains_skill(norm, alias):
            found[canonical.lower()] = canonical

    if extra_candidates:
        for raw_skill in extra_candidates:
            candidate = raw_skill.strip()
            if not candidate:
                continue
            cand_norm = normalize_for_matching(candidate)
            if cand_norm in CANONICAL_SKILLS:
                canonical = CANONICAL_SKILLS[cand_norm]
                if _contains_skill(norm, cand_norm) or _contains_skill(norm, canonical.lower()):
                    found[canonical.lower()] = canonical
            elif _contains_skill(norm, cand_norm):
                found[cand_norm] = candidate
    return sorted(found.values(), key=str.lower)


def estimate_years_experience(cv_text: str) -> float:
    """Estimate years of experience from explicit mentions and date ranges in CV text."""
    norm = normalize_for_matching(cv_text)
    explicit_matches = re.findall(r"(\d+(?:[.,]\d+)?)\s*\+?\s*(?:years?|yrs?|nam)\b", norm)
    explicit_years = [float(m.replace(",", ".")) for m in explicit_matches if float(m.replace(",", ".")) <= 40]

    year_ranges = re.findall(r"\b(20\d{2}|19\d{2})\s*[-–—to]+\s*(20\d{2}|present|now|hien tai)\b", norm)
    current_year = date.today().year
    span_years = 0.0
    for start_s, end_s in year_ranges:
        start_y = int(start_s)
        end_y = current_year if end_s in {"present", "now", "hien tai"} else int(end_s)
        if 1980 <= start_y <= end_y <= current_year + 1:
            span_years += min(15.0, float(max(1, end_y - start_y)))

    best = max(explicit_years or [0.0])
    if span_years > 0:
        best = max(best, min(25.0, span_years))
    return round(best, 1)


def compute_tfidf_cosine(text_a: str, text_b: str) -> float:
    """Compute TF-IDF cosine similarity (unigram + bigram) between two documents (0.0 - 1.0)."""
    tokens_a = tokenize_terms(text_a)
    tokens_b = tokenize_terms(text_b)
    if not tokens_a or not tokens_b:
        return 0.0

    bigrams_a = [f"{tokens_a[i]}_{tokens_a[i+1]}" for i in range(len(tokens_a) - 1)]
    bigrams_b = [f"{tokens_b[i]}_{tokens_b[i+1]}" for i in range(len(tokens_b) - 1)]
    doc_a = tokens_a + bigrams_a
    doc_b = tokens_b + bigrams_b

    tf_a = Counter(doc_a)
    tf_b = Counter(doc_b)
    vocab = set(tf_a) | set(tf_b)

    vec_a: dict[str, float] = {}
    vec_b: dict[str, float] = {}
    for term in vocab:
        df = (1 if term in tf_a else 0) + (1 if term in tf_b else 0)
        idf = math.log((2.0 + 1.0) / (df + 1.0)) + 1.0
        if term in tf_a:
            vec_a[term] = (1.0 + math.log(tf_a[term])) * idf
        if term in tf_b:
            vec_b[term] = (1.0 + math.log(tf_b[term])) * idf

    dot = sum(vec_a.get(t, 0.0) * vec_b.get(t, 0.0) for t in set(vec_a) & set(vec_b))
    norm_a = math.sqrt(sum(v * v for v in vec_a.values()))
    norm_b = math.sqrt(sum(v * v for v in vec_b.values()))
    if norm_a == 0.0 or norm_b == 0.0:
        return 0.0
    return max(0.0, min(1.0, dot / (norm_a * norm_b)))


def compute_bm25_overlap(query_text: str, doc_text: str) -> float:
    """Normalized BM25-style overlap score (0.0 - 1.0) between query terms and document."""
    q_terms = list(dict.fromkeys(tokenize_terms(query_text)))
    d_terms = tokenize_terms(doc_text)
    if not q_terms or not d_terms:
        return 0.0

    tf = Counter(d_terms)
    avgdl = max(40.0, float(len(d_terms)))
    k1 = 1.5
    b = 0.75
    dl = float(len(d_terms))
    raw_score = 0.0
    max_possible = 0.0
    for term in q_terms:
        freq = tf.get(term, 0)
        max_possible += 1.0
        if freq > 0:
            denom = freq + k1 * (1.0 - b + b * (dl / avgdl))
            raw_score += (freq * (k1 + 1.0)) / denom / (k1 + 1.0) * 1.4
    return max(0.0, min(1.0, raw_score / max(1.0, max_possible)))


def analyze_cv_heuristics(cv_text: str, target_role: str = "") -> CvEvaluation:
    """Deterministic multi-criterion CV evaluation rubric."""
    cleaned = cv_text.strip()
    norm = normalize_for_matching(cleaned)
    words = re.findall(r"\S+", cleaned)
    word_count = len(words)

    detected_sections: list[str] = []
    missing_sections: list[str] = []
    for section, patterns in SECTION_PATTERNS.items():
        if any(re.search(pat, norm) for pat in patterns):
            detected_sections.append(section)
        else:
            missing_sections.append(section)

    structure_score = int(round((len(detected_sections) / len(SECTION_PATTERNS)) * 80))
    if 180 <= word_count <= 1400:
        structure_score += 20
    elif word_count >= 80:
        structure_score += 10
    structure_score = max(0, min(100, structure_score))

    metrics_matches = re.findall(
        r"(?:\b\d+(?:[.,]\d+)?\s*(?:%|ms|s|x|k|m|trieu|ty|nguoi|users?|requests?|rps|kpi)\b|"
        r"\b(?:giam|tang|toi uu|improved|reduced|increased)\s+\d+)",
        norm,
    )
    action_hits = sum(1 for verb in ACTION_VERBS if re.search(rf"\b{re.escape(verb)}\b", norm))
    impact_score = min(100, len(metrics_matches) * 16 + min(8, action_hits) * 6)
    if word_count >= 60 and impact_score < 20:
        impact_score = 20

    skills = extract_skills(cleaned)
    skills_score = min(100, len(skills) * 10 + (15 if "skills" in detected_sections else 0))

    years = estimate_years_experience(cleaned)
    bullet_lines = [
        line.strip()
        for line in cleaned.splitlines()
        if re.match(r"^\s*[-*•▪◦]\s+", line) or len(line.strip()) > 35
    ]
    exp_score = min(100, int(years * 15) + min(10, len(bullet_lines)) * 5 + (15 if "experience" in detected_sections else 0))

    long_lines = [line for line in cleaned.splitlines() if len(line) > 220]
    has_non_ascii_garble = cleaned.count("\ufffd") > 2
    ats_score = 85
    if word_count < 100:
        ats_score -= 30
    if len(long_lines) > 3:
        ats_score -= 10
    if has_non_ascii_garble:
        ats_score -= 25
    if "contact" not in detected_sections:
        ats_score -= 15
    if "skills" in detected_sections and skills:
        ats_score += 15
    ats_score = max(10, min(100, ats_score))

    if target_role:
        role_overlap = compute_bm25_overlap(target_role, cleaned)
        skills_score = min(100, int(skills_score * 0.85 + role_overlap * 25))

    overall = int(
        round(
            structure_score * 0.20
            + impact_score * 0.25
            + skills_score * 0.25
            + exp_score * 0.15
            + ats_score * 0.15
        )
    )
    overall = max(0, min(100, overall))
    grade = "A" if overall >= 85 else "B" if overall >= 70 else "C" if overall >= 55 else "D"

    strengths: list[str] = []
    weaknesses: list[str] = []
    suggestions: list[str] = []
    rewrites: list[str] = []

    if len(skills) >= 5:
        strengths.append(f"Thể hiện rõ {len(skills)} kỹ năng chuyên môn ({', '.join(skills[:6])}).")
    else:
        weaknesses.append("Số lượng từ khóa kỹ năng chuyên môn còn ít, dễ bị bộ lọc ATS bỏ sót.")
        suggestions.append("Bổ sung mục Kỹ năng (Skills) phân nhóm rõ ràng: Ngôn ngữ, Framework, Database, DevOps.")

    if len(metrics_matches) >= 2:
        strengths.append(f"Có {len(metrics_matches)} số liệu định lượng kết quả công việc.")
    else:
        weaknesses.append("Thiếu số liệu định lượng (%, thời gian phản hồi, quy mô người dùng, KPI đạt được).")
        suggestions.append("Áp dụng công thức STAR/XYZ cho mỗi gạch đầu dòng kinh nghiệm để lượng hóa tác động.")
        rewrites.append(
            "Trước: Tham gia phát triển backend API bằng Python. -> Sau: Thiết kế và tối ưu REST API bằng FastAPI & PostgreSQL, giảm độ trễ p95 xuống 35% cho 20.000+ người dùng."
        )

    if not missing_sections:
        strengths.append("Cấu trúc CV đầy đủ các phần thiết yếu (Liên hệ, Giới thiệu, Kinh nghiệm, Kỹ năng, Học vấn).")
    else:
        missing_vi = ", ".join(missing_sections)
        weaknesses.append(f"Thiếu hoặc chưa rõ tiêu đề các mục: {missing_vi}.")
        suggestions.append(f"Bổ sung tiêu đề chuẩn cho các mục còn thiếu ({missing_vi}) để tăng điểm ATS.")

    if years > 0:
        strengths.append(f"Nhận diện khoảng {years:g} năm kinh nghiệm từ mô tả và mốc thời gian.")

    if not rewrites:
        rewrites.append(
            "Gợi ý nhấn mạnh thành tựu đầu dòng: 'Dẫn dắt/triển khai <tính năng> bằng <công nghệ>, giúp tăng <chỉ số>% hiệu suất xử lý.'"
        )

    summary = (
        f"CV đạt {overall}/100 điểm (Hạng {grade}). "
        f"Nhận diện {len(skills)} kỹ năng, ~{years:g} năm kinh nghiệm, độ dài {word_count} từ."
    )

    return CvEvaluation(
        overall_score=overall,
        grade=grade,
        section_scores=CvSectionScores(
            structure_clarity=structure_score,
            impact_quantification=impact_score,
            skills_coverage=skills_score,
            experience_depth=exp_score,
            ats_readability=ats_score,
        ),
        detected_skills=skills,
        estimated_years_experience=years,
        detected_sections=detected_sections,
        missing_sections=missing_sections,
        strengths=strengths,
        weaknesses=weaknesses,
        improvement_suggestions=suggestions,
        rewritten_bullets=rewrites,
        summary=summary,
        scoring_mode="deterministic",
    )


def analyze_profile_heuristics(profile: ProfileSnapshot, target_role: str = "") -> ProfileEvaluation:
    """Evaluate completeness, consistency, and recruiter readiness of a PRO candidate profile."""
    missing_fields: list[str] = []
    consistency_notes: list[str] = []
    strengths: list[str] = []
    recommendations: list[str] = []

    basic_score = 0
    if profile.display_name.strip():
        basic_score += 40
    else:
        missing_fields.append("displayName")
    if profile.location.strip():
        basic_score += 25
    else:
        missing_fields.append("location")
    if profile.contact_email.strip():
        basic_score += 20
    else:
        missing_fields.append("contactEmail")
    if profile.avatar_file_id:
        basic_score += 15
    else:
        missing_fields.append("avatarFileId")

    headline = profile.headline.strip()
    headline_score = 0
    if headline:
        headline_score = 55
        if len(headline) >= 20:
            headline_score += 25
        if "|" in headline or "-" in headline or any(k in headline.lower() for k in ("engineer", "developer", "analyst", "manager", "designer", "intern", "chuyen vien", "ky su")):
            headline_score += 20
        if target_role and compute_bm25_overlap(target_role, headline) > 0.15:
            headline_score = min(100, headline_score + 10)
        strengths.append("Headline nghề nghiệp đã được thiết lập.")
    else:
        missing_fields.append("headline")
        recommendations.append("Cập nhật headline nêu rõ vị trí mục tiêu + thế mạnh cốt lõi (vd: 'Backend Engineer | Python, FastAPI, PostgreSQL').")

    exp_score = 0
    if profile.experiences:
        base_exp = min(60, len(profile.experiences) * 30)
        described = sum(1 for e in profile.experiences if len(e.description.strip()) >= 40)
        desc_bonus = min(40, described * 20)
        exp_score = min(100, base_exp + desc_bonus)
        strengths.append(f"Đã khai báo {len(profile.experiences)} kinh nghiệm làm việc.")
        if described < len(profile.experiences):
            recommendations.append("Bổ sung mô tả chi tiết (>= 40 ký tự) và kết quả đạt được cho các kinh nghiệm còn trống.")
    else:
        missing_fields.append("experiences")
        recommendations.append("Thêm ít nhất 1 kinh nghiệm làm việc hoặc dự án thực tế vào hồ sơ PRO.")

    skill_names = [s.name.strip() for s in profile.skills if s.name.strip()]
    if len(skill_names) >= 8:
        skills_score = 100
    elif skill_names:
        skills_score = min(90, len(skill_names) * 12)
    else:
        skills_score = 0
        missing_fields.append("skills")
        recommendations.append("Thêm từ 5–12 kỹ năng cốt lõi để tăng khả năng xuất hiện trong tìm kiếm ứng viên.")

    edu_score = 0
    if profile.education:
        edu_score += 65
    else:
        missing_fields.append("education")
    if profile.certificates:
        edu_score += 35
    else:
        recommendations.append("Bổ sung chứng chỉ chuyên môn (nếu có) để gia tăng độ tin cậy hồ sơ.")
    edu_score = min(100, edu_score)

    vis_score = 40 if profile.visibility else 20
    if profile.featured:
        vis_score = min(100, vis_score + 60)
        strengths.append(f"Có {len(profile.featured)} mục nổi bật (Featured) minh họa năng lực.")
    else:
        recommendations.append("Gắn 1–3 dự án/bài viết vào mục Nổi bật (Featured) ở đầu hồ sơ.")

    exp_text = " ".join(f"{e.title} {e.company_text} {e.description}" for e in profile.experiences)
    if skill_names and exp_text.strip():
        exp_skills_norm = {s.lower() for s in extract_skills(exp_text, skill_names)}
        unbacked = [s for s in skill_names if s.lower() not in exp_skills_norm]
        if unbacked:
            consistency_notes.append(
                f"{len(unbacked)} kỹ năng ({', '.join(unbacked[:5])}) chưa được nhắc tới trong phần mô tả kinh nghiệm."
            )
            recommendations.append(
                f"Đưa các kỹ năng {', '.join(unbacked[:3])} vào ngữ cảnh dự án/kinh nghiệm cụ thể để tăng độ thuyết phục."
            )
        else:
            consistency_notes.append("Danh sách kỹ năng khớp nhất quán với mô tả kinh nghiệm làm việc.")

    overall = int(
        round(
            basic_score * 0.15
            + headline_score * 0.15
            + exp_score * 0.30
            + skills_score * 0.20
            + edu_score * 0.10
            + vis_score * 0.10
        )
    )
    overall = max(0, min(100, overall))
    tier = "All-Star" if overall >= 80 else "Intermediate" if overall >= 50 else "Starter"
    summary = (
        f"Hồ sơ đạt {overall}/100 điểm (Mức {tier}). "
        f"Hiện có {len(profile.experiences)} kinh nghiệm, {len(skill_names)} kỹ năng, {len(profile.education)} học vấn."
    )

    return ProfileEvaluation(
        completeness_score=overall,
        tier=tier,
        breakdown=ProfileSectionBreakdown(
            basic_info=basic_score,
            headline_branding=headline_score,
            experience=exp_score,
            skills=skills_score,
            education_certificates=edu_score,
            featured_and_visibility=vis_score,
        ),
        missing_fields=missing_fields,
        consistency_notes=consistency_notes,
        strengths=strengths,
        recommendations=recommendations,
        summary=summary,
        scoring_mode="deterministic",
    )


def compute_cv_job_similarity(
    cv_text: str,
    job: JobItem,
    profile_skills: list[str] | None = None,
) -> CvJobMatch:
    """Compute hybrid CV-to-JD similarity combining canonical skill matching, TF-IDF cosine, and BM25."""
    combined_candidate_text = cv_text.strip()
    if profile_skills:
        combined_candidate_text = f"{combined_candidate_text}\nSkills: {', '.join(profile_skills)}"

    jd_text = "\n".join(
        part for part in [job.title, job.level, job.mode, job.location, " ".join(job.skills), job.requirements, job.description] if part
    )

    required_skills = [s.strip() for s in job.skills if s.strip()]
    if not required_skills:
        required_skills = extract_skills(jd_text)

    candidate_skills = extract_skills(combined_candidate_text, extra_candidates=required_skills)
    candidate_skill_norm = {normalize_for_matching(s): s for s in candidate_skills}

    matched: list[str] = []
    missing: list[str] = []
    seen_req: set[str] = set()
    for req in required_skills:
        req_norm = normalize_for_matching(req)
        canonical = CANONICAL_SKILLS.get(req_norm, req)
        canon_norm = normalize_for_matching(canonical)
        if canon_norm in seen_req:
            continue
        seen_req.add(canon_norm)
        if req_norm in candidate_skill_norm or canon_norm in candidate_skill_norm:
            matched.append(canonical)
        else:
            missing.append(canonical)

    req_norm_set = {normalize_for_matching(m) for m in matched} | {normalize_for_matching(m) for m in missing}
    bonus = [s for s in candidate_skills if normalize_for_matching(s) not in req_norm_set]

    if required_skills:
        skill_ratio = len(matched) / max(1, len(matched) + len(missing))
        skill_score = int(round(skill_ratio * 100))
    else:
        skill_score = int(round(compute_bm25_overlap(jd_text, combined_candidate_text) * 100))

    tfidf_score = compute_tfidf_cosine(combined_candidate_text, jd_text)
    bm25_score = compute_bm25_overlap(jd_text, combined_candidate_text)
    semantic_score = int(round((tfidf_score * 0.55 + bm25_score * 0.45) * 100))
    semantic_score = max(0, min(100, semantic_score))

    title_alignment = compute_bm25_overlap(f"{job.title} {job.level}", combined_candidate_text)
    years = estimate_years_experience(cv_text)
    exp_score = int(round(min(100.0, title_alignment * 70.0 + min(30.0, years * 10.0))))
    if not job.title:
        exp_score = semantic_score

    overall = int(round(skill_score * 0.50 + semantic_score * 0.30 + exp_score * 0.20))
    overall = max(0, min(100, overall))
    fit_level = "HIGH" if overall >= 72 else "MEDIUM" if overall >= 45 else "LOW"

    gaps: list[str] = []
    tips: list[str] = []
    if missing:
        gaps.append(f"Thiếu {len(missing)} kỹ năng so với yêu cầu tin tuyển dụng: {', '.join(missing)}.")
        tips.append(
            f"Nếu bạn đã từng sử dụng {', '.join(missing[:3])}, hãy bổ sung rõ vào mục Kỹ năng và Kinh nghiệm trong CV."
        )
    else:
        gaps.append("CV đã bao phủ toàn bộ các kỹ năng cốt lõi được liệt kê trong tin tuyển dụng.")

    if semantic_score < 45:
        gaps.append("Mức độ trùng khớp ngữ cảnh/thuật ngữ chuyên ngành với mô tả công việc còn thấp.")
        tips.append("Điều chỉnh phần Tóm tắt mục tiêu và gạch đầu dòng kinh nghiệm sát với trách nhiệm nêu trong JD.")

    if matched:
        tips.append(f"Đưa các kỹ năng khớp trực tiếp ({', '.join(matched[:4])}) lên nhóm đầu CV để tăng điểm ATS.")

    summary = (
        f"Mức độ tương đồng đạt {overall}% ({fit_level}) cho vị trí '{job.title or 'Công việc mục tiêu'}'. "
        f"Khớp {len(matched)}/{len(matched) + len(missing)} kỹ năng yêu cầu."
    )

    return CvJobMatch(
        job_id=job.id if job.id != "inline-jd" else None,
        job_title=job.title,
        company=job.company,
        similarity_score=overall,
        skill_match_score=skill_score,
        semantic_similarity_score=semantic_score,
        experience_alignment_score=exp_score,
        fit_level=fit_level,
        matched_skills=matched,
        missing_skills=missing,
        bonus_skills=bonus[:10],
        gap_analysis=gaps,
        tailoring_tips=tips,
        summary=summary,
        scoring_mode="hybrid_deterministic",
    )
