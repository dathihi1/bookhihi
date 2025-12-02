import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { profileService } from '../api/profileService';
import Navbar from '../components/common/Navbar';
import Footer from '../components/common/Footer';
import Loading from '../components/common/Loading';
import './ProfilePage.css';

function ProfilePage() {
  const navigate = useNavigate();
  const { user, isAuthenticated, logout } = useAuth();
  
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState(false);
  const [formData, setFormData] = useState({});

  useEffect(() => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }

    const fetchProfile = async () => {
      try {
        const response = await profileService.getProfile();
        setProfile(response.result || response);
        setFormData(response.result || response);
      } catch (err) {
        console.error('Error fetching profile:', err);
      } finally {
        setLoading(false);
      }
    };

    fetchProfile();
  }, [isAuthenticated, navigate]);

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSave = async () => {
    try {
      await profileService.updateProfile(formData);
      setProfile(formData);
      setEditing(false);
    } catch (err) {
      console.error('Error updating profile:', err);
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  if (loading) {
    return (
      <div className="profile-page">
        <Navbar />
        <Loading fullScreen text="Đang tải..." />
      </div>
    );
  }

  return (
    <div className="profile-page">
      <Navbar />

      <main className="container">
        <div className="profile-header">
          <h1>Hồ sơ cá nhân</h1>
        </div>

        <div className="profile-content">
          <aside className="profile-sidebar">
            <div className="profile-avatar">
              <span className="avatar-text">
                {user?.username?.[0]?.toUpperCase() || 'U'}
              </span>
            </div>
            <h2 className="profile-name">{user?.username}</h2>
            <p className="profile-email">{profile?.email || user?.email}</p>

            <nav className="profile-nav">
              <button className="nav-item active">Thông tin</button>
              <button className="nav-item" onClick={() => navigate('/bookshelf')}>
                Tủ sách
              </button>
              <button className="nav-item" onClick={() => navigate('/bookshelf?tab=history')}>
                Lịch sử đọc
              </button>
              <button className="nav-item danger" onClick={handleLogout}>
                Đăng xuất
              </button>
            </nav>
          </aside>

          <div className="profile-main">
            <div className="profile-card">
              <div className="card-header">
                <h3>Thông tin cá nhân</h3>
                {!editing && (
                  <button className="btn btn-secondary btn-sm" onClick={() => setEditing(true)}>
                    Chỉnh sửa
                  </button>
                )}
              </div>

              <div className="profile-form">
                <div className="form-group">
                  <label>Tên đăng nhập</label>
                  <input
                    type="text"
                    name="username"
                    value={formData.username || ''}
                    onChange={handleChange}
                    disabled={!editing}
                  />
                </div>

                <div className="form-group">
                  <label>Email</label>
                  <input
                    type="email"
                    name="email"
                    value={formData.email || ''}
                    onChange={handleChange}
                    disabled={!editing}
                  />
                </div>

                <div className="form-group">
                  <label>Họ và tên</label>
                  <input
                    type="text"
                    name="fullName"
                    value={formData.fullName || ''}
                    onChange={handleChange}
                    disabled={!editing}
                    placeholder="Nhập họ và tên"
                  />
                </div>

                <div className="form-group">
                  <label>Giới thiệu</label>
                  <textarea
                    name="bio"
                    value={formData.bio || ''}
                    onChange={handleChange}
                    disabled={!editing}
                    placeholder="Viết vài dòng giới thiệu về bạn..."
                    rows={4}
                  />
                </div>

                {editing && (
                  <div className="form-actions">
                    <button className="btn btn-secondary" onClick={() => setEditing(false)}>
                      Hủy
                    </button>
                    <button className="btn btn-primary" onClick={handleSave}>
                      Lưu thay đổi
                    </button>
                  </div>
                )}
              </div>
            </div>

            <div className="profile-card">
              <div className="card-header">
                <h3>Thống kê</h3>
              </div>
              <div className="stats-grid">
                <div className="stat-item">
                  <span className="stat-value">{profile?.booksRead || 0}</span>
                  <span className="stat-label">Truyện đã đọc</span>
                </div>
                <div className="stat-item">
                  <span className="stat-value">{profile?.chaptersRead || 0}</span>
                  <span className="stat-label">Chương đã đọc</span>
                </div>
                <div className="stat-item">
                  <span className="stat-value">{profile?.bookshelfCount || 0}</span>
                  <span className="stat-label">Trong tủ sách</span>
                </div>
                <div className="stat-item">
                  <span className="stat-value">{profile?.commentsCount || 0}</span>
                  <span className="stat-label">Bình luận</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
}

export default ProfilePage;

