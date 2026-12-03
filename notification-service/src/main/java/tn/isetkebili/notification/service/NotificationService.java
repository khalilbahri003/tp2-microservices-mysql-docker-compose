package tn.isetkebili.notification.service;

import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.isetkebili.notification.dto.CreateNotificationRequest;
import tn.isetkebili.notification.entity.Notification;
import tn.isetkebili.notification.exception.NotificationNotFoundException;
import tn.isetkebili.notification.repository.NotificationRepository;

@Service
@Transactional
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification create(CreateNotificationRequest request) {
        Notification notification = new Notification(
                request.getCustomerId(), request.getMessage(), request.getType());
        return notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<Notification> findAll() {
        return notificationRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 100));
    }

    @Transactional(readOnly = true)
    public Notification findById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Notification> findByCustomerId(Long customerId) {
        return notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }
}
