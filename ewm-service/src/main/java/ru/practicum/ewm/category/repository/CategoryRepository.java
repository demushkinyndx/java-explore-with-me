package ru.practicum.ewm.category.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.category.model.Category;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, Long id);

	@Query(value = """
			SELECT * FROM categories
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<Category> findPage(@Param("from") Integer from, @Param("size") Integer size);
}
