// =====================================================
// BookHiHi Sample Data - MongoDB
// For chapter_service and comment_service databases
// =====================================================

// Connect to admin database first
db = db.getSiblingDB('admin');

// =====================================================
// CHAPTER SERVICE DATABASE
// =====================================================
db = db.getSiblingDB('chapter_service');

// Clear existing data
db.chapters.drop();

// Sample chapters for books
const chapters = [];

// Book 1: Đấu Phá Thương Khung (100 chapters)
for (let i = 1; i <= 10; i++) {
    chapters.push({
        bookId: Long(1),
        chapterNumber: i,
        title: `Thiếu Niên Tiêu Viêm - Phần ${i}`,
        content: `Chương ${i} - Đấu Phá Thương Khung

Tiêu Viêm ngồi xếp bằng trong phòng tu luyện của mình, ánh nến leo lắt chiếu sáng khuôn mặt kiên nghị của cậu. Ba năm trước, cậu từng là thiên tài được cả gia tộc kỳ vọng, nhưng giờ đây...

"Đấu khí... tại sao ngươi lại bỏ ta đi?" Tiêu Viêm nắm chặt tay, ánh mắt tràn đầy uất ức.

Trong lòng cậu, một luồng ý chí mãnh liệt dâng lên. Dù có phải trả bất cứ giá nào, cậu cũng sẽ lấy lại những gì đã mất!

Bỗng nhiên, chiếc nhẫn cổ xưa trên ngón tay cậu phát ra ánh sáng kỳ lạ...

"Tiểu tử, cuối cùng ngươi cũng đánh thức ta rồi!" Một giọng nói cổ xưa vang lên trong tâm trí.

Đây chính là bước ngoặt cuộc đời Tiêu Viêm - sự thức tỉnh của Dược Lão, một Đẩu Thánh từ hàng ngàn năm trước...`,
        wordCount: 1500 + Math.floor(Math.random() * 500),
        publishedDate: new Date(Date.now() - (100 - i) * 24 * 60 * 60 * 1000),
        updatedDate: new Date(),
        isPremium: i > 8,
        viewCount: Long(Math.floor(Math.random() * 50000) + 10000)
    });
}

// Book 2: Phàm Nhân Tu Tiên (10 chapters)
for (let i = 1; i <= 10; i++) {
    chapters.push({
        bookId: Long(2),
        chapterNumber: i,
        title: `Lập Ước Bái Sư - Phần ${i}`,
        content: `Chương ${i} - Phàm Nhân Tu Tiên

Hàn Lập đứng trước cổng Thất Huyền Môn, ánh mắt đầy kiên định. Cậu ta biết rõ, với căn cơ tầm thường của mình, con đường tu tiên sẽ vô cùng gian nan.

"Không có căn cơ thì sao? Ta sẽ dùng nghị lực để bù đắp!" Hàn Lập tự nhủ trong lòng.

Bước qua cánh cổng, một thế giới hoàn toàn mới mở ra trước mắt cậu. Núi non trùng điệp, mây mù bao phủ, từng đoàn đệ tử bay lượn trên không trung...

Từ giây phút này, cuộc đời của một phàm nhân bắt đầu thay đổi. Dù con đường phía trước đầy chông gai, Hàn Lập vẫn không hề chùn bước.

"Một ngày nào đó, ta sẽ chứng minh cho tất cả thấy - phàm nhân cũng có thể tu tiên!"`,
        wordCount: 1400 + Math.floor(Math.random() * 500),
        publishedDate: new Date(Date.now() - (100 - i) * 24 * 60 * 60 * 1000),
        updatedDate: new Date(),
        isPremium: i > 7,
        viewCount: Long(Math.floor(Math.random() * 40000) + 8000)
    });
}

// Book 3: Ngã Dục Phong Thiên (10 chapters)
for (let i = 1; i <= 10; i++) {
    chapters.push({
        bookId: Long(3),
        chapterNumber: i,
        title: `Khởi Điểm Tu Chân - Phần ${i}`,
        content: `Chương ${i} - Ngã Dục Phong Thiên

Một thế giới rộng lớn, nơi cường giả có thể dịch chuyển sơn hà, phá vỡ không gian. Ở đây, chỉ có kẻ mạnh mới có thể tồn tại.

Mục Thanh Đồng nhìn bầu trời xanh thẳm, lòng tràn đầy khát vọng. Cậu muốn bay lên cao, muốn chạm đến đỉnh cao nhất của võ đạo.

"Phong Thiên! Ta muốn phong thiên!"

Tiếng gầm vang lên giữa núi rừng, như thể một con mãnh thú vừa thức tỉnh. Đây không chỉ là khát vọng, mà là lời thề với trời đất.

Từ hôm nay, Mục Thanh Đồng sẽ bước trên con đường không thể quay đầu - con đường phong thiên!`,
        wordCount: 1300 + Math.floor(Math.random() * 500),
        publishedDate: new Date(Date.now() - (60 - i) * 24 * 60 * 60 * 1000),
        updatedDate: new Date(),
        isPremium: false,
        viewCount: Long(Math.floor(Math.random() * 30000) + 5000)
    });
}

// Book 4: Thần Đạo Đan Tôn (8 chapters)
for (let i = 1; i <= 8; i++) {
    chapters.push({
        bookId: Long(4),
        chapterNumber: i,
        title: `Đan Dược Chi Lộ - Phần ${i}`,
        content: `Chương ${i} - Thần Đạo Đan Tôn

Lửa đan bốc lên ngùn ngụt trong lò luyện đan, ánh lửa đỏ rực chiếu sáng cả căn phòng nhỏ. Trần Phong điều khiển ngọn lửa một cách thuần thục, mồ hôi rơi xuống như mưa.

"Thất bại... lại thất bại!" Cậu nắm chặt viên đan vụn nát trong tay.

Nhưng trong đôi mắt ấy không có sự tuyệt vọng, chỉ có quyết tâm cháy bỏng. Mỗi lần thất bại, cậu lại học được một bài học mới.

"Đan dược chi lộ, không có đường tắt. Chỉ có kiên trì và nỗ lực mới có thể đạt đến đỉnh cao!"

Với tinh thần ấy, Trần Phong tiếp tục con đường luyện đan của mình. Một ngày nào đó, cậu sẽ trở thành Đan Tôn - bậc thầy luyện đan vĩ đại nhất!`,
        wordCount: 1350 + Math.floor(Math.random() * 500),
        publishedDate: new Date(Date.now() - (45 - i) * 24 * 60 * 60 * 1000),
        updatedDate: new Date(),
        isPremium: false,
        viewCount: Long(Math.floor(Math.random() * 25000) + 4000)
    });
}

// Book 5: Toàn Chức Pháp Sư (10 chapters)
for (let i = 1; i <= 10; i++) {
    chapters.push({
        bookId: Long(5),
        chapterNumber: i,
        title: `Ma Pháp Thức Tỉnh - Phần ${i}`,
        content: `Chương ${i} - Toàn Chức Pháp Sư

Mạc Phàm mở mắt, nhìn xung quanh căn phòng quen thuộc mà lạ lẫm. Tất cả đều giống hệt, nhưng có điều gì đó khác biệt...

"Đây là... thế giới song song?" Cậu ngồi dậy, nhìn ra ngoài cửa sổ.

Bên ngoài, những chiếc xe không còn chạy bằng động cơ, mà bay lơ lửng trong không trung. Người ta không dùng điện thoại, mà sử dụng pháp thuật để liên lạc.

Đây là thế giới mà thay vì phát triển khoa học, con người đã phát triển ma pháp. Và Mạc Phàm - một thanh niên bình thường - bỗng nhiên tỉnh dậy trong thế giới này với ký ức về thế giới cũ.

"Vậy thì... ta phải trở thành pháp sư mạnh nhất!"`,
        wordCount: 1450 + Math.floor(Math.random() * 500),
        publishedDate: new Date(Date.now() - (55 - i) * 24 * 60 * 60 * 1000),
        updatedDate: new Date(),
        isPremium: i > 8,
        viewCount: Long(Math.floor(Math.random() * 35000) + 6000)
    });
}

// Books 6-10: 5 chapters each
const bookTitles = {
    6: { name: 'Vũ Động Càn Khôn', chapters: ['Lâm Động', 'Nhập Môn', 'Thử Luyện', 'Đại Chiến', 'Đột Phá'] },
    7: { name: 'Tiên Nghịch', chapters: ['Nghịch Thiên', 'Tu Chân', 'Thành Tiên', 'Đại Đạo', 'Vô Song'] },
    8: { name: 'Trạch Thiên Ký', chapters: ['Trường Sinh', 'Kỳ Ngộ', 'Tu Đạo', 'Thiên Cơ', 'Định Mệnh'] },
    9: { name: 'Tuyệt Thế Đường Môn', chapters: ['Soul Land', 'Đấu Hồn', 'Giác Tỉnh', 'Chiến Đấu', 'Trưởng Thành'] },
    10: { name: 'Đại Chúa Tể', chapters: ['Khởi Đầu', 'Tiến Bước', 'Vượt Qua', 'Chiến Thắng', 'Đỉnh Cao'] }
};

for (let bookId = 6; bookId <= 10; bookId++) {
    const book = bookTitles[bookId];
    for (let i = 0; i < book.chapters.length; i++) {
        chapters.push({
            bookId: Long(bookId),
            chapterNumber: i + 1,
            title: book.chapters[i],
            content: `Chương ${i + 1} - ${book.name}

Đây là nội dung mẫu của chương ${i + 1} trong bộ truyện ${book.name}. Câu chuyện kể về những cuộc phiêu lưu, những thử thách và sự trưởng thành của nhân vật chính.

Mỗi bước đi đều là một bài học, mỗi thất bại đều là động lực để tiến về phía trước. Trong thế giới tu luyện rộng lớn này, chỉ có những ai kiên trì đến cùng mới có thể đạt được ước mơ của mình.

"Con đường phía trước còn dài, nhưng ta sẽ không bỏ cuộc!" - Đó là lời thề của những người tu luyện chân chính.

[Nội dung chi tiết của chương sẽ được cập nhật sau...]`,
            wordCount: 1200 + Math.floor(Math.random() * 400),
            publishedDate: new Date(Date.now() - (50 - i * 5) * 24 * 60 * 60 * 1000),
            updatedDate: new Date(),
            isPremium: false,
            viewCount: Long(Math.floor(Math.random() * 20000) + 3000)
        });
    }
}

// Insert all chapters
db.chapters.insertMany(chapters);

// Create indexes
db.chapters.createIndex({ bookId: 1, chapterNumber: 1 }, { unique: true });
db.chapters.createIndex({ bookId: 1, publishedDate: -1 });

print("Chapter service: " + db.chapters.countDocuments() + " chapters inserted");

// =====================================================
// COMMENT SERVICE DATABASE
// =====================================================
db = db.getSiblingDB('comment_service');

// Clear existing data
db.comments.drop();

// Sample comments
const comments = [
    // Comments for Book 1
    {
        bookId: Long(1),
        chapterId: null,
        userId: "user1-uuid-0002-0000-000000000002",
        content: "Đấu Phá Thương Khung là một trong những bộ truyện hay nhất tôi từng đọc! Tiêu Viêm quá ngầu!",
        parentCommentId: null,
        likeCount: 152,
        createdAt: new Date(Date.now() - 30 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 30 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(1),
        chapterId: null,
        userId: "user2-uuid-0003-0000-000000000003",
        content: "Tôi thích nhân vật Dược Lão nhất, ông ấy thật sự là một người thầy tuyệt vời!",
        parentCommentId: null,
        likeCount: 89,
        createdAt: new Date(Date.now() - 25 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 25 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    // Comments for Book 2
    {
        bookId: Long(2),
        chapterId: null,
        userId: "user1-uuid-0002-0000-000000000002",
        content: "Phàm Nhân Tu Tiên rất hay! Hàn Lập là ví dụ điển hình của việc kiên trì sẽ thành công.",
        parentCommentId: null,
        likeCount: 120,
        createdAt: new Date(Date.now() - 20 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 20 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(2),
        chapterId: null,
        userId: "mod01-uuid-0004-0000-000000000004",
        content: "Cốt truyện được xây dựng rất chặt chẽ, từng chi tiết đều có ý nghĩa.",
        parentCommentId: null,
        likeCount: 75,
        createdAt: new Date(Date.now() - 15 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 15 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    // Comments for Book 3
    {
        bookId: Long(3),
        chapterId: null,
        userId: "user2-uuid-0003-0000-000000000003",
        content: "Ngã Dục Phong Thiên có thế giới quan rất rộng lớn và hấp dẫn!",
        parentCommentId: null,
        likeCount: 95,
        createdAt: new Date(Date.now() - 10 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 10 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    // More comments for other books
    {
        bookId: Long(4),
        chapterId: null,
        userId: "user1-uuid-0002-0000-000000000002",
        content: "Thần Đạo Đan Tôn rất hay cho những ai thích chủ đề luyện đan!",
        parentCommentId: null,
        likeCount: 67,
        createdAt: new Date(Date.now() - 8 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 8 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(5),
        chapterId: null,
        userId: "user2-uuid-0003-0000-000000000003",
        content: "Toàn Chức Pháp Sư có setting rất mới lạ, thế giới song song với ma pháp thay vì khoa học!",
        parentCommentId: null,
        likeCount: 88,
        createdAt: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(6),
        chapterId: null,
        userId: "user1-uuid-0002-0000-000000000002",
        content: "Vũ Động Càn Khôn cùng tác giả với Đấu Phá, chất lượng không hề kém!",
        parentCommentId: null,
        likeCount: 102,
        createdAt: new Date(Date.now() - 3 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 3 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(7),
        chapterId: null,
        userId: "mod01-uuid-0004-0000-000000000004",
        content: "Tiên Nghịch là kinh điển của Nhĩ Căn, không thể bỏ qua!",
        parentCommentId: null,
        likeCount: 130,
        createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    },
    {
        bookId: Long(8),
        chapterId: null,
        userId: "user2-uuid-0003-0000-000000000003",
        content: "Trạch Thiên Ký có cốt truyện rất sâu sắc và cảm động.",
        parentCommentId: null,
        likeCount: 78,
        createdAt: new Date(Date.now() - 1 * 24 * 60 * 60 * 1000),
        updatedAt: new Date(Date.now() - 1 * 24 * 60 * 60 * 1000),
        status: "ACTIVE"
    }
];

// Insert comments
db.comments.insertMany(comments);

// Create indexes
db.comments.createIndex({ bookId: 1, createdAt: -1 });
db.comments.createIndex({ chapterId: 1, createdAt: -1 });
db.comments.createIndex({ userId: 1, createdAt: -1 });

print("Comment service: " + db.comments.countDocuments() + " comments inserted");
print("MongoDB sample data inserted successfully!");

