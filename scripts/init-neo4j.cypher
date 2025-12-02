// =====================================================
// BookHiHi Sample Data - Neo4j
// For profile_service database
// =====================================================

// Clear existing data
MATCH (n) DETACH DELETE n;

// Create User Profiles
CREATE (admin:user_profile {
    id: 'profile-admin-001',
    userId: 'admin-uuid-0001-0000-000000000001',
    firstName: 'Admin',
    lastName: 'BookHiHi',
    dob: date('1990-01-01'),
    city: 'Hà Nội'
})

CREATE (user1:user_profile {
    id: 'profile-user1-002',
    userId: 'user1-uuid-0002-0000-000000000002',
    firstName: 'Nguyen',
    lastName: 'Van A',
    dob: date('1995-05-15'),
    city: 'Hồ Chí Minh'
})

CREATE (user2:user_profile {
    id: 'profile-user2-003',
    userId: 'user2-uuid-0003-0000-000000000003',
    firstName: 'Tran',
    lastName: 'Thi B',
    dob: date('1998-08-20'),
    city: 'Đà Nẵng'
})

CREATE (mod:user_profile {
    id: 'profile-mod-004',
    userId: 'mod01-uuid-0004-0000-000000000004',
    firstName: 'Le',
    lastName: 'Van C',
    dob: date('1992-03-10'),
    city: 'Hải Phòng'
})

// Create relationships (optional - for social features)
// User1 follows User2
CREATE (user1)-[:FOLLOWS]->(user2)
CREATE (user1)-[:FOLLOWS]->(mod)
CREATE (user2)-[:FOLLOWS]->(user1)
CREATE (mod)-[:FOLLOWS]->(admin)

// Return all profiles
RETURN admin, user1, user2, mod;

