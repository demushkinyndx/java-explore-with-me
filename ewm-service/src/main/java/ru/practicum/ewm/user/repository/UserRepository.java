package ru.practicum.ewm.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.user.model.User;

import java.util.Collection;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByEmail(String email);

	@Query(value = """
			SELECT * FROM users
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<User> findPage(@Param("from") Integer from, @Param("size") Integer size);

	@Query(value = """
			SELECT * FROM users
			WHERE id IN (:ids)
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<User> findPageByIdIn(@Param("ids") Collection<Long> ids,
							  @Param("from") Integer from,
							  @Param("size") Integer size);
}
