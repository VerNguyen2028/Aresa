"use client";
export default function ErrorPage({ reset }: { reset: () => void }) {
  return (
    <main className="standalone-empty">
      <h1>Chưa thể hiển thị nội dung</h1>
      <p>Có lỗi khi tải trang. Dữ liệu đã lưu của bạn vẫn được giữ lại.</p>
      <button className="btn btn-primary" onClick={reset}>
        Thử lại
      </button>
    </main>
  );
}
