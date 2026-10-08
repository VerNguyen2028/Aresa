import Link from "next/link";
export default function NotFound() {
  return (
    <main className="standalone-empty">
      <strong className="brand">aresa.</strong>
      <h1>Không tìm thấy trang</h1>
      <p>Đường dẫn này không còn tồn tại. Hãy trở lại bảng tin để tiếp tục.</p>
      <Link href="/feed" className="btn btn-primary">
        Về bảng tin
      </Link>
    </main>
  );
}
