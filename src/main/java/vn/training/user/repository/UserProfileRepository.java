package vn.training.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.training.user.entity.UserProfile;

// id của profile chính là id của user
@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {}
