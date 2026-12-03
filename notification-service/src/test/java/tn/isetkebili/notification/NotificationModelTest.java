package tn.isetkebili.notification;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tn.isetkebili.notification.dto.CreateNotificationRequest;
import tn.isetkebili.notification.entity.Notification;
import tn.isetkebili.notification.entity.NotificationStatus;
import tn.isetkebili.notification.entity.NotificationType;

class NotificationModelTest {
    private static Validator validator;
    private static AutoCloseable validatorFactory;

    @BeforeAll
    static void setUpValidator() {
        var factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
        validatorFactory = factory::close;
    }

    @AfterAll
    static void closeValidator() throws Exception {
        validatorFactory.close();
    }

    @Test
    void prePersistSetsCreationTimeAndPendingStatus() {
        Notification notification = new Notification(
                42L, "Transfer completed", NotificationType.TRANSFER_COMPLETED);

        ReflectionTestUtils.invokeMethod(notification, "onCreate");

        assertThat(notification.getCreatedAt()).isNotNull().isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDING);
    }

    @Test
    void requestRequiresCustomerMessageAndType() {
        CreateNotificationRequest request = new CreateNotificationRequest();

        assertThat(validator.validate(request)).hasSize(3);
    }

    @Test
    void requestRejectsMessagesLongerThan500Characters() {
        CreateNotificationRequest request = new CreateNotificationRequest();
        request.setCustomerId(7L);
        request.setMessage("x".repeat(501));
        request.setType(NotificationType.ACCOUNT_CREATED);

        assertThat(validator.validate(request))
                .anySatisfy(violation -> assertThat(violation.getPropertyPath().toString()).isEqualTo("message"));
    }
}
