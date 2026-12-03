package tn.isetkebili.notification.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.isetkebili.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByOrderByCreatedAtDesc();

    List<Notification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
