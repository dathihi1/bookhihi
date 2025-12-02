-- =====================================================
-- BookHiHi Sample Data - MySQL
-- For identity_service and book_service databases
-- IMPORTANT: Run with UTF-8 encoding
-- =====================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- =====================================================
-- IDENTITY SERVICE DATABASE
-- =====================================================
CREATE DATABASE IF NOT EXISTS identity_service 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;
USE identity_service;

-- Permissions
INSERT INTO permission (name, description) VALUES
('CREATE_USER', 'Create new users'),
('UPDATE_USER', 'Update user information'),
('DELETE_USER', 'Delete users'),
('VIEW_USER', 'View user information'),
('MANAGE_ROLES', 'Manage roles and permissions'),
('MANAGE_BOOKS', 'Manage books (create, update, delete)'),
('MODERATE_COMMENTS', 'Moderate comments')
ON DUPLICATE KEY UPDATE description = VALUES(description);

-- Roles
INSERT INTO role (name, description) VALUES
('ADMIN', 'Administrator with full access'),
('USER', 'Regular user'),
('MODERATOR', 'Moderator with limited admin access')
ON DUPLICATE KEY UPDATE description = VALUES(description);

-- Role-Permission mappings
INSERT INTO role_permissions (role_name, permissions_name) VALUES
('ADMIN', 'CREATE_USER'),
('ADMIN', 'UPDATE_USER'),
('ADMIN', 'DELETE_USER'),
('ADMIN', 'VIEW_USER'),
('ADMIN', 'MANAGE_ROLES'),
('ADMIN', 'MANAGE_BOOKS'),
('ADMIN', 'MODERATE_COMMENTS'),
('MODERATOR', 'VIEW_USER'),
('MODERATOR', 'MANAGE_BOOKS'),
('MODERATOR', 'MODERATE_COMMENTS'),
('USER', 'VIEW_USER')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- Users (password: 123456 - BCrypt encoded)
INSERT INTO user (id, username, password, first_name, last_name, dob) VALUES
('admin-uuid-0001-0000-000000000001', 'admin', '$2a$10$N.vW5g9VHHPpGJ.3p7OqP.WbVMKPMHR1fLb5dQXYd.Q5lW5E5q3uK', 'Admin', 'BookHiHi', '1990-01-01'),
('user1-uuid-0002-0000-000000000002', 'user1', '$2a$10$N.vW5g9VHHPpGJ.3p7OqP.WbVMKPMHR1fLb5dQXYd.Q5lW5E5q3uK', 'Nguyen', 'Van A', '1995-05-15'),
('user2-uuid-0003-0000-000000000003', 'user2', '$2a$10$N.vW5g9VHHPpGJ.3p7OqP.WbVMKPMHR1fLb5dQXYd.Q5lW5E5q3uK', 'Tran', 'Thi B', '1998-08-20'),
('mod01-uuid-0004-0000-000000000004', 'moderator', '$2a$10$N.vW5g9VHHPpGJ.3p7OqP.WbVMKPMHR1fLb5dQXYd.Q5lW5E5q3uK', 'Le', 'Van C', '1992-03-10')
ON DUPLICATE KEY UPDATE username = VALUES(username);

-- User-Role mappings
INSERT INTO user_roles (user_id, roles_name) VALUES
('admin-uuid-0001-0000-000000000001', 'ADMIN'),
('user1-uuid-0002-0000-000000000002', 'USER'),
('user2-uuid-0003-0000-000000000003', 'USER'),
('mod01-uuid-0004-0000-000000000004', 'MODERATOR')
ON DUPLICATE KEY UPDATE user_id = VALUES(user_id);

-- =====================================================
-- BOOK SERVICE DATABASE
-- =====================================================
CREATE DATABASE IF NOT EXISTS book_service 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;
USE book_service;

-- Fix table charset if exists
ALTER DATABASE book_service CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Delete existing books to re-insert with correct encoding
DELETE FROM book_genres WHERE book_id > 0;
DELETE FROM books WHERE id > 0;

-- Books
INSERT INTO books (id, title, author, description, cover_image, status, view_count, rating, rating_count, chapter_count, featured, created_at, updated_at) VALUES
(1, 'Đấu Phá Thương Khung', 'Thiên Tàm Thổ Đậu', 'Đấu khí đại lục, không có phép thuật nhưng tồn tại võ thuật huy hoàng nhất. Một thanh niên thiên tài sa sút, một ngày nọ trong chiếc nhẫn có linh hồn cổ xưa thức tỉnh...', 'https://example.com/covers/dau-pha-thuong-khung.jpg', 'COMPLETED', 1500000, 4.8, 25000, 100, true, NOW(), NOW()),
(2, 'Phàm Nhân Tu Tiên', 'Vong Ngữ', 'Một tiểu tử nghèo không có căn cơ tiên nhưng lại có ý chí kiên cường, từng bước từng bước tiến vào con đường tu tiên...', 'https://example.com/covers/pham-nhan-tu-tien.jpg', 'COMPLETED', 1200000, 4.7, 20000, 85, true, NOW(), NOW()),
(3, 'Ngã Dục Phong Thiên', 'Nhĩ Căn', 'Một thế giới nơi người tu luyện theo đuổi cảnh giới vô thượng, nơi trời đất bao la nhưng chỉ có kẻ mạnh mới có thể tồn tại...', 'https://example.com/covers/nga-duc-phong-thien.jpg', 'ONGOING', 800000, 4.6, 15000, 60, true, NOW(), NOW()),
(4, 'Thần Đạo Đan Tôn', 'Cô Đơn Địa Phi', 'Tu luyện thần thông, luyện đan thành tiên. Một người tu luyện đan dược từ nơi hoang vắng bước ra thế giới rộng lớn...', 'https://example.com/covers/than-dao-dan-ton.jpg', 'ONGOING', 600000, 4.5, 12000, 45, false, NOW(), NOW()),
(5, 'Toàn Chức Pháp Sư', 'Loạn', 'Một thế giới song song nơi con người không phát triển khoa học mà phát triển ma pháp. Một thanh niên bình thường tỉnh dậy trong thế giới này...', 'https://example.com/covers/toan-chuc-phap-su.jpg', 'ONGOING', 700000, 4.4, 10000, 55, true, NOW(), NOW()),
(6, 'Vũ Động Càn Khôn', 'Thiên Tàm Thổ Đậu', 'Đại đạo tranh phong, vạn giới tranh bá. Một thiếu niên từ thị trấn nhỏ bước chân vào thế giới tu luyện đầy cạm bẫy...', 'https://example.com/covers/vu-dong-can-khon.jpg', 'COMPLETED', 950000, 4.6, 18000, 75, false, NOW(), NOW()),
(7, 'Tiên Nghịch', 'Nhĩ Căn', 'Nghịch lại trời để thành tiên, đạp đổ tất cả để thay đổi số mệnh. Vương Lâm với tính cách kiên nghị từng bước chinh phục đại đạo...', 'https://example.com/covers/tien-nghich.jpg', 'COMPLETED', 850000, 4.7, 16000, 70, false, NOW(), NOW()),
(8, 'Trạch Thiên Ký', 'Miêu Nị', 'Trong một đêm đầy sao, một câu chuyện tình yêu và trưởng thành bắt đầu. Trần Trường Sinh mang theo gánh nặng gia tộc tìm kiếm con đường sống...', 'https://example.com/covers/trach-thien-ky.jpg', 'COMPLETED', 650000, 4.5, 11000, 50, true, NOW(), NOW()),
(9, 'Tuyệt Thế Đường Môn', 'Đường Gia Tam Thiếu', 'Một thế giới soul land với đấu hồn kỳ diệu. Một câu chuyện về tình bạn, tình yêu và sức mạnh...', 'https://example.com/covers/tuyet-the-duong-mon.jpg', 'ONGOING', 550000, 4.3, 9000, 40, false, NOW(), NOW()),
(10, 'Đại Chúa Tể', 'Thiên Tàm Thổ Đậu', 'Đại thiên thế giới, cường giả như lâm. Mục Phong với thiên phú phi phàm từng bước chinh phục đỉnh cao võ đạo...', 'https://example.com/covers/dai-chu-te.jpg', 'COMPLETED', 780000, 4.6, 14000, 65, false, NOW(), NOW());

-- Book Genres
INSERT INTO book_genres (book_id, genre) VALUES
(1, 'Tiên Hiệp'), (1, 'Huyền Huyễn'), (1, 'Nhiệt Huyết'),
(2, 'Tiên Hiệp'), (2, 'Tu Chân'), (2, 'Kinh Điển'),
(3, 'Tiên Hiệp'), (3, 'Tu Chân'), (3, 'Hành Động'),
(4, 'Tiên Hiệp'), (4, 'Luyện Đan'), (4, 'Tu Chân'),
(5, 'Huyền Huyễn'), (5, 'Đô Thị'), (5, 'Dị Giới'),
(6, 'Huyền Huyễn'), (6, 'Nhiệt Huyết'), (6, 'Phiêu Lưu'),
(7, 'Tiên Hiệp'), (7, 'Tu Chân'), (7, 'Kinh Điển'),
(8, 'Tiên Hiệp'), (8, 'Ngôn Tình'), (8, 'Lãng Mạn'),
(9, 'Huyền Huyễn'), (9, 'Đấu Hồn'), (9, 'Nhiệt Huyết'),
(10, 'Huyền Huyễn'), (10, 'Đại Thế Giới'), (10, 'Nhiệt Huyết');

SELECT 'MySQL sample data inserted successfully with UTF-8!' AS result;
