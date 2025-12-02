import { Link } from 'react-router-dom';
import './Footer.css';

function Footer() {
  return (
    <footer className="footer">
      <div className="container">
        <div className="footer-content">
          <div className="footer-brand">
            <Link to="/" className="footer-logo">
              <span className="brand-icon">📚</span>
              <span className="brand-text">BookHiHi</span>
            </Link>
            <p className="footer-tagline">
              Nền tảng đọc truyện online miễn phí với hàng ngàn tác phẩm hay.
            </p>
          </div>

          <div className="footer-links">
            <div className="footer-column">
              <h4>Khám phá</h4>
              <Link to="/browse">Thể loại</Link>
              <Link to="/ranking">Xếp hạng</Link>
              <Link to="/browse?status=completed">Truyện hoàn thành</Link>
              <Link to="/browse?sort=latest">Mới cập nhật</Link>
            </div>

            <div className="footer-column">
              <h4>Thể loại phổ biến</h4>
              <Link to="/browse?genre=tien-hiep">Tiên Hiệp</Link>
              <Link to="/browse?genre=kiem-hiep">Kiếm Hiệp</Link>
              <Link to="/browse?genre=ngon-tinh">Ngôn Tình</Link>
              <Link to="/browse?genre=do-thi">Đô Thị</Link>
            </div>

            <div className="footer-column">
              <h4>Hỗ trợ</h4>
              <Link to="/about">Giới thiệu</Link>
              <Link to="/contact">Liên hệ</Link>
              <Link to="/faq">FAQ</Link>
              <Link to="/terms">Điều khoản</Link>
            </div>
          </div>
        </div>

        <div className="footer-bottom">
          <p className="copyright">
            © 2024 BookHiHi. All rights reserved.
          </p>
          <div className="footer-social">
            <a href="#" aria-label="Facebook" className="social-link">
              <svg viewBox="0 0 24 24" fill="currentColor">
                <path d="M18 2h-3a5 5 0 0 0-5 5v3H7v4h3v8h4v-8h3l1-4h-4V7a1 1 0 0 1 1-1h3z"/>
              </svg>
            </a>
            <a href="#" aria-label="Discord" className="social-link">
              <svg viewBox="0 0 24 24" fill="currentColor">
                <path d="M20.317 4.37a19.791 19.791 0 0 0-4.885-1.515.074.074 0 0 0-.079.037c-.21.375-.444.864-.608 1.25a18.27 18.27 0 0 0-5.487 0 12.64 12.64 0 0 0-.617-1.25.077.077 0 0 0-.079-.037A19.736 19.736 0 0 0 3.677 4.37a.07.07 0 0 0-.032.027C.533 9.046-.32 13.58.099 18.057a.082.082 0 0 0 .031.057 19.9 19.9 0 0 0 5.993 3.03.078.078 0 0 0 .084-.028c.462-.63.874-1.295 1.226-1.994a.076.076 0 0 0-.041-.106 13.107 13.107 0 0 1-1.872-.892.077.077 0 0 1-.008-.128 10.2 10.2 0 0 0 .372-.292.074.074 0 0 1 .077-.01c3.928 1.793 8.18 1.793 12.062 0a.074.074 0 0 1 .078.01c.12.098.246.198.373.292a.077.077 0 0 1-.006.127 12.299 12.299 0 0 1-1.873.892.077.077 0 0 0-.041.107c.36.698.772 1.362 1.225 1.993a.076.076 0 0 0 .084.028 19.839 19.839 0 0 0 6.002-3.03.077.077 0 0 0 .032-.054c.5-5.177-.838-9.674-3.549-13.66a.061.061 0 0 0-.031-.03zM8.02 15.33c-1.183 0-2.157-1.085-2.157-2.419 0-1.333.956-2.419 2.157-2.419 1.21 0 2.176 1.096 2.157 2.42 0 1.333-.956 2.418-2.157 2.418zm7.975 0c-1.183 0-2.157-1.085-2.157-2.419 0-1.333.955-2.419 2.157-2.419 1.21 0 2.176 1.096 2.157 2.42 0 1.333-.946 2.418-2.157 2.418z"/>
              </svg>
            </a>
          </div>
        </div>
      </div>
    </footer>
  );
}

export default Footer;

