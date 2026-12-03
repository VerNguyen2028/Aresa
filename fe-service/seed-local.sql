-- Sample company posts for the local Aresa demo catalog.
INSERT INTO feed_post (id, author_id, company_id, author_name, body, published_at)
VALUES
    ('78b10008-0225-4bed-b004-000000000003', '78b10003-0225-4bed-b004-000000000003',
     '78b10002-0225-4bed-b004-000000000003', 'Phần mềm Mây Lạc (Demo)',
     'Tuần này, đội kỹ thuật dành một buổi để cùng xem lại những phần khó bảo trì nhất của sản phẩm. Kết quả khá bất ngờ: ba thay đổi nhỏ trong luồng kiểm thử đã giúp nhóm phát hiện lỗi sớm hơn. Các bạn thường cải thiện quy trình review code từ đâu?', now() - interval '0 hours'),
    ('78b10008-0225-4bed-b004-000000000001', '78b10003-0225-4bed-b004-000000000001',
     '78b10002-0225-4bed-b004-000000000001', 'Sổ sách Lam Phương (Demo)',
     'Cuối tháng là lúc nhóm kế toán đối chiếu nhiều nguồn số liệu cùng lúc. Một thói quen mà đội mình thấy hữu ích là ghi lại nguồn của từng điều chỉnh ngay khi làm để người rà soát có thể kiểm tra nhanh hơn.', now() - interval '1 hours'),
    ('78b10008-0225-4bed-b004-000000000005', '78b10003-0225-4bed-b004-000000000005',
     '78b10002-0225-4bed-b004-000000000005', 'Địa ốc Terrala (Demo)',
     'Đội khảo sát vừa hoàn thành chuyến đi thực địa đầu tháng. Khi so sánh các khu vực, tụi mình ưu tiên quan sát kết nối giao thông và tiện ích mà cư dân thực sự dùng hằng ngày. Đây cũng là hai chủ đề được trao đổi nhiều nhất trong buổi tổng kết.', now() - interval '2 hours'),
    ('78b10008-0225-4bed-b004-000000000007', '78b10003-0225-4bed-b004-000000000007',
     '78b10002-0225-4bed-b004-000000000007', 'Tài chính Viễn Lam (Demo)',
     'Buổi học nội bộ tháng này dành cho cách đọc báo cáo dòng tiền. Nhóm phân tích dùng cùng một bộ số liệu để thảo luận và ghi chú giả định của từng người. Các thành viên mới có dịp đặt câu hỏi trực tiếp với người phụ trách.', now() - interval '3 hours'),
    ('78b10008-0225-4bed-b004-000000000004', '78b10003-0225-4bed-b004-000000000004',
     '78b10002-0225-4bed-b004-000000000004', 'Nền tảng Hải Lưu (Demo)',
     'Đội sản phẩm vừa tổ chức một buổi chia sẻ về khả năng tiếp cận trên web. Nhóm thử thao tác chỉ bằng bàn phím và phát hiện vài điểm nhỏ có thể cải thiện ngay, như thứ tự chuyển tiêu điểm và nhãn nút trên biểu mẫu.', now() - interval '4 hours')
ON CONFLICT (id) DO NOTHING;
