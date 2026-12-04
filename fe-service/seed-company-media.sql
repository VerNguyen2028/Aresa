-- Add assets to the 20 companies in the local demo catalog.
\set ON_ERROR_STOP on
\encoding UTF8

\connect aresa_org
BEGIN;
UPDATE public.company_page
SET logo_file_id = ('78b10009-0225-4bed-b004-' || right(company_id::text, 12))::uuid,
    version = version + 1,
    updated_at = now()
WHERE company_id BETWEEN '78b10002-0225-4bed-b004-000000000001' AND '78b10002-0225-4bed-b004-000000000020'
  AND slug LIKE 'demo-%'
  AND logo_file_id IS NULL;
COMMIT;

\connect aresa_feed
BEGIN;
ALTER TABLE feed_post
    ADD COLUMN IF NOT EXISTS author_logo_url text,
    ADD COLUMN IF NOT EXISTS image_url text,
    ADD COLUMN IF NOT EXISTS image_alt text;

INSERT INTO feed_post (id, author_id, company_id, author_name, body,
                       author_logo_url, image_url, image_alt, published_at)
SELECT sample.id::uuid, sample.author_id::uuid, sample.company_id::uuid, sample.author_name,
       COALESCE(NULLIF(sample.body, ''), 'Chia sẻ từ đội ngũ ' || sample.author_name || '.'),
       sample.author_logo_url, sample.image_url, sample.image_alt,
       now() - make_interval(hours => sample.age_hours)
FROM (VALUES
    ('78b10008-0225-4bed-b004-000000000001', '78b10003-0225-4bed-b004-000000000001', '78b10002-0225-4bed-b004-000000000001', 'Sổ sách Lam Phương (Demo)', 'Cuối tháng, đội Lam Phương ghi lại nguồn của từng điều chỉnh khi đối chiếu chứng từ. Nhờ vậy người rà soát có thể tìm lại số liệu nhanh ngay trong buổi tổng hợp.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000001.png', '/demo/company-posts/demo-so-sach-lam-phuong.webp', 'Hai đồng nghiệp cùng rà soát hồ sơ và chứng từ', 1),
    ('78b10008-0225-4bed-b004-000000000002', '78b10003-0225-4bed-b004-000000000002', '78b10002-0225-4bed-b004-000000000002', 'Kiểm toán Lục Vân (Demo)', 'Đội kiểm toán vừa thử cách chia hồ sơ theo từng câu hỏi kiểm tra. Mỗi nhóm có thể rà lại cùng một nguồn số liệu và ghi rõ phần cần khách hàng xác nhận.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000002.png', '/demo/company-posts/demo-kiem-toan-luc-van.webp', 'Nhóm dự án đối chiếu tài liệu trong buổi làm việc', 2),
    ('78b10008-0225-4bed-b004-000000000003', '78b10003-0225-4bed-b004-000000000003', '78b10002-0225-4bed-b004-000000000003', 'Phần mềm Mây Lạc (Demo)', 'Đội kỹ thuật Mây Lạc vừa dành một buổi rà lại các phần khó bảo trì. Nhóm bổ sung ca kiểm thử cho ba bước dễ nhầm trong luồng xử lý đơn hàng.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000003.png', '/demo/company-posts/demo-phan-mem-may-lac.webp', 'Màn hình lập trình trong không gian làm việc của đội kỹ thuật', 3),
    ('78b10008-0225-4bed-b004-000000000004', '78b10003-0225-4bed-b004-000000000004', '78b10002-0225-4bed-b004-000000000004', 'Nền tảng Hải Lưu (Demo)', 'Hải Lưu có một buổi thử dùng sản phẩm chỉ bằng bàn phím. Nhóm ghi lại những chỗ khó tìm và bổ sung nhãn rõ hơn cho các nút trên biểu mẫu.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000004.png', '/demo/company-posts/demo-nen-tang-hai-luu.webp', 'Nhóm sản phẩm cùng xem lại bản thiết kế', 4),
    ('78b10008-0225-4bed-b004-000000000005', '78b10003-0225-4bed-b004-000000000005', '78b10002-0225-4bed-b004-000000000005', 'Địa ốc Terrala (Demo)', 'Đội Terrala vừa đi khảo sát một số khu dân cư. Nhóm dành thời gian quan sát lối đi, điểm dừng xe và các tiện ích có thể đến bằng cách đi bộ.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000005.png', '/demo/company-posts/demo-dia-oc-terrala.webp', 'Các tòa nhà trong khu đô thị nhìn từ trên cao', 5),
    ('78b10008-0225-4bed-b004-000000000006', '78b10003-0225-4bed-b004-000000000006', '78b10002-0225-4bed-b004-000000000006', 'Quản lý tòa nhà Vườn Sơn (Demo)', 'Từ đợt khảo sát mặt bằng mới, đội Vườn Sơn đang chuẩn hóa danh sách kiểm tra ánh sáng, lối đi và các khu vực bảo trì để khách thuê dễ đối chiếu.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000006.png', '/demo/company-posts/demo-quan-ly-toa-nha-vuon-son.webp', 'Công trình nhà ở hiện đại với khoảng sân mở', 6),
    ('78b10008-0225-4bed-b004-000000000007', '78b10003-0225-4bed-b004-000000000007', '78b10002-0225-4bed-b004-000000000007', 'Tài chính Viễn Lam (Demo)', 'Buổi chia sẻ nội bộ tháng này của Viễn Lam dành cho cách đọc báo cáo dòng tiền. Cả nhóm dùng cùng một bộ dữ liệu, so sánh giả định rồi giải thích kết quả của mình.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000007.png', '/demo/company-posts/demo-tai-chinh-vien-lam.webp', 'Nhóm chuyên viên thảo luận tài liệu trong phòng họp', 7),
    ('78b10008-0225-4bed-b004-000000000008', '78b10003-0225-4bed-b004-000000000008', '78b10002-0225-4bed-b004-000000000008', 'Thanh toán Hoa Tiêu (Demo)', 'Đội Hoa Tiêu dành một buổi thử quy trình đối soát mới. Tụi mình đưa các trường hợp hoàn tiền, giao dịch lệch ngày và chứng từ bổ sung vào cùng một bài tập.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000008.png', '/demo/company-posts/demo-thanh-toan-hoa-tieu.webp', 'Nhóm vận hành làm việc với tài liệu và máy tính', 8),
    ('78b10008-0225-4bed-b004-000000000009', '78b10003-0225-4bed-b004-000000000009', '78b10002-0225-4bed-b004-000000000009', 'Vận tải Bến Gió (Demo)', 'Một buổi theo ca ở Bến Gió bắt đầu từ khâu kiểm tra kiện hàng. Mỗi bàn giao đều có người đối chiếu vị trí nhận và ghi chú những kiện cần xử lý riêng.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000009.png', '/demo/company-posts/demo-van-tai-ben-gio.webp', 'Kiện hàng và xe nâng ở khu vực tập kết', 9),
    ('78b10008-0225-4bed-b004-000000000010', '78b10003-0225-4bed-b004-000000000010', '78b10002-0225-4bed-b004-000000000010', 'Kho vận Lưu Sa (Demo)', 'Đội kho đang thử cách bố trí lại khu xử lý đơn. Mục tiêu là rút ngắn quãng đường lấy hàng và giúp nhân viên mới nhận biết các dãy kệ nhanh hơn.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000010.png', '/demo/company-posts/demo-kho-van-luu-sa.webp', 'Nhân viên xử lý kiện hàng giữa các dãy kệ', 10),
    ('78b10008-0225-4bed-b004-000000000011', '78b10003-0225-4bed-b004-000000000011', '78b10002-0225-4bed-b004-000000000011', 'Truyền thông Điểm Nắng (Demo)', 'Điểm Nắng vừa tổ chức một buổi chia sẻ về cách lên ý tưởng cho chiến dịch địa phương. Cả nhóm chọn một sản phẩm và thử trình bày ba cách kể câu chuyện của nó.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000011.png', '/demo/company-posts/demo-truyen-thong-diem-nang.webp', 'Người tham dự trong một buổi chia sẻ tại nơi làm việc', 11),
    ('78b10008-0225-4bed-b004-000000000012', '78b10003-0225-4bed-b004-000000000012', '78b10002-0225-4bed-b004-000000000012', 'Studio Mộc Phố (Demo)', 'Một dự án nhận diện ở Mộc Phố thường bắt đầu bằng bảng tư liệu màu sắc, chất liệu và cách thương hiệu hiện diện tại cửa hàng. Từ đó nhóm mới chọn hướng thiết kế để làm thử.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000012.png', '/demo/company-posts/demo-studio-moc-pho.webp', 'Đội sáng tạo trao đổi ý tưởng bằng giấy ghi chú', 12),
    ('78b10008-0225-4bed-b004-000000000013', '78b10003-0225-4bed-b004-000000000013', '78b10002-0225-4bed-b004-000000000013', 'Học viện Mầm Văn (Demo)', 'Tuần này, lớp kỹ năng của Mầm Văn chia nhóm nhỏ để luyện thuyết trình. Mỗi nhóm được góp ý về cách mở bài và cách dùng ví dụ dễ hiểu cho người nghe.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000013.png', '/demo/company-posts/demo-hoc-vien-mam-van.webp', 'Người hướng dẫn trình bày nội dung trên bảng', 13),
    ('78b10008-0225-4bed-b004-000000000014', '78b10003-0225-4bed-b004-000000000014', '78b10002-0225-4bed-b004-000000000014', 'Giáo dục Điểm Tựa (Demo)', 'Đội Điểm Tựa đang thử cấu trúc bài học ngắn hơn. Mỗi bài có một ví dụ thực hành và một câu hỏi để người học kiểm tra mình đã nắm được nội dung chưa.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000014.png', '/demo/company-posts/demo-giao-duc-diem-tua.webp', 'Góc học tập làm việc với máy tính và bàn ghế', 14),
    ('78b10008-0225-4bed-b004-000000000015', '78b10003-0225-4bed-b004-000000000015', '78b10002-0225-4bed-b004-000000000015', 'Phòng khám Ngọc Thảo (Demo)', 'Đội Ngọc Thảo đang rà lại phần hướng dẫn trước buổi khám. Nhóm tập trung vào các thông tin người bệnh cần chuẩn bị để buổi trao đổi với bác sĩ thuận tiện hơn.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000015.png', '/demo/company-posts/demo-phong-kham-ngoc-thao.webp', 'Bác sĩ trao đổi với bệnh nhân trong phòng khám', 15),
    ('78b10008-0225-4bed-b004-000000000016', '78b10003-0225-4bed-b004-000000000016', '78b10002-0225-4bed-b004-000000000016', 'Thiết bị y khoa Nhật Sương (Demo)', 'Đội Nhật Sương tổ chức một buổi hướng dẫn đọc tài liệu thiết bị. Nhóm kỹ thuật minh họa cách ghi lại lịch kiểm tra và báo lỗi để cơ sở y tế dễ theo dõi.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000016.png', '/demo/company-posts/demo-thiet-bi-y-khoa-nhat-suong.webp', 'Nhân viên y tế xem tài liệu trong phòng tư vấn', 16),
    ('78b10008-0225-4bed-b004-000000000017', '78b10003-0225-4bed-b004-000000000017', '78b10002-0225-4bed-b004-000000000017', 'Bán lẻ Phố Mây (Demo)', 'Phố Mây đang thử cách sắp xếp nhóm sản phẩm theo nhu cầu sử dụng. Đội cửa hàng ghi lại những câu hỏi khách hay hỏi để bổ sung bảng hướng dẫn tại quầy.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000017.png', '/demo/company-posts/demo-ban-le-pho-may.webp', 'Khu trưng bày hàng hóa trong cửa hàng', 17),
    ('78b10008-0225-4bed-b004-000000000018', '78b10003-0225-4bed-b004-000000000018', '78b10002-0225-4bed-b004-000000000018', 'Gia dụng Hạt Gốm (Demo)', 'Hạt Gốm dành một buổi ghé xưởng để tìm hiểu từ khâu tạo hình đến chọn men. Nhóm sẽ dùng những ghi chú này để giới thiệu rõ hơn cách bảo quản đồ gốm cho khách.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000018.png', '/demo/company-posts/demo-gia-dung-hat-gom.webp', 'Các nghệ nhân làm việc tại một xưởng gốm', 18),
    ('78b10008-0225-4bed-b004-000000000019', '78b10003-0225-4bed-b004-000000000019', '78b10002-0225-4bed-b004-000000000019', 'Cơ khí Đá Lam (Demo)', 'Đội Đá Lam đang rà lại checklist kiểm tra trước ca. Nhóm kỹ thuật thống nhất cách ghi kích thước và sai số để người nhận ca đọc được ngay các thông tin cần theo dõi.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000019.png', '/demo/company-posts/demo-co-khi-da-lam.webp', 'Kỹ thuật viên gia công kim loại tại xưởng', 19),
    ('78b10008-0225-4bed-b004-000000000020', '78b10003-0225-4bed-b004-000000000020', '78b10002-0225-4bed-b004-000000000020', 'Bao bì Hương Lục (Demo)', 'Đội Hương Lục vừa thử cách đánh dấu từng lô giấy trước khi đưa vào sản xuất. Nhờ đó nhóm đóng gói có thể truy lại nguồn vật tư khi cần kiểm tra chất lượng.', '/demo/company-brands/78b10009-0225-4bed-b004-000000000020.png', '/demo/company-posts/demo-bao-bi-huong-luc.webp', 'Khu vực kho và vật tư đóng gói', 20)
) AS sample(id, author_id, company_id, author_name, body, author_logo_url, image_url, image_alt, age_hours)
ON CONFLICT (id) DO UPDATE SET
    author_logo_url = EXCLUDED.author_logo_url,
    image_url = EXCLUDED.image_url,
    image_alt = EXCLUDED.image_alt
WHERE feed_post.company_id = EXCLUDED.company_id;
COMMIT;
