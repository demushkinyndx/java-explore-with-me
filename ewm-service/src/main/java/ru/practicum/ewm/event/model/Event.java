package ru.practicum.ewm.event.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.proxy.HibernateProxy;
import ru.practicum.ewm.category.model.Category;
import ru.practicum.ewm.user.model.User;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "events")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Краткое описание
	@Column(nullable = false, length = 2000)
	private String annotation;

	// Категория
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	// Дата и время создания события (в формате "yyyy-MM-dd HH:mm:ss")
	@Column(nullable = false)
	private LocalDateTime createdOn;

	// Полное описание события
	@Column(nullable = false, length = 7000)
	private String description;

	// Дата и время на которые намечено событие (в формате "yyyy-MM-dd HH:mm:ss")
	@Column(name = "event_date", nullable = false)
	private LocalDateTime eventDate;

	// Пользователь (краткая информация)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "initiator_id", nullable = false)
	private User initiator;

	// Широта и долгота места проведения события
	@Embedded
	private Location location;

	// Нужно ли оплачивать участие
	@Column(nullable = false)
	private Boolean paid;

	// Ограничение на количество участников. Значение 0 - означает отсутствие ограничения
	@Column(name = "participant_limit", nullable = false)
	private Integer participantLimit;

	// Дата и время публикации события (в формате "yyyy-MM-dd HH:mm:ss")
	private LocalDateTime publishedOn;

	// Нужна ли пре-модерация заявок на участие
	@Column(name = "request_moderation", nullable = false)
	private Boolean requestModeration;

	// Список состояний жизненного цикла события
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private EventState state;

	// Заголовок
	@Column(nullable = false, length = 120)
	private String title;

	@Override
	public final boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null) {
			return false;
		}
		Class<?> oEffectiveClass = o instanceof HibernateProxy hibernateProxy
				? hibernateProxy.getHibernateLazyInitializer().getPersistentClass()
				: o.getClass();
		Class<?> thisEffectiveClass = this instanceof HibernateProxy hibernateProxy
				? hibernateProxy.getHibernateLazyInitializer().getPersistentClass()
				: this.getClass();
		if (thisEffectiveClass != oEffectiveClass) {
			return false;
		}
		Event that = (Event) o;
		return getId() != null && Objects.equals(getId(), that.getId());
	}

	@Override
	public final int hashCode() {
		return this instanceof HibernateProxy hibernateProxy
				? hibernateProxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
				: getClass().hashCode();
	}
}
