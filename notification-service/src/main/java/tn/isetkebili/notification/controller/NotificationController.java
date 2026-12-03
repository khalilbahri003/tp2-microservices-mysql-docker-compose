package tn.isetkebili.notification.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isetkebili.notification.dto.CreateNotificationRequest;
import tn.isetkebili.notification.entity.Notification;
import tn.isetkebili.notification.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<Notification> create(@Valid @RequestBody CreateNotificationRequest request) {
        Notification created = notificationService.create(request);
        return ResponseEntity.created(URI.create("/api/notifications/" + created.getId()))
                .body(created);
    }

    @GetMapping
    public List<Notification> findAll() {
        return notificationService.findAll();
    }

    @GetMapping("/{id}")
    public Notification findById(@PathVariable Long id) {
        return notificationService.findById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<Notification> findByCustomerId(@PathVariable Long customerId) {
        return notificationService.findByCustomerId(customerId);
    }
}
