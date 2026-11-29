package ru.practicum.ewm.compilation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.ewm.compilation.model.Compilation;

import java.util.List;
import java.util.Optional;

public interface CompilationRepository extends JpaRepository<Compilation, Long> {

	@Query(value = """
			SELECT * FROM compilations
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<Compilation> findPage(@Param("from") Integer from, @Param("size") Integer size);

	@Query(value = """
			SELECT * FROM compilations
			WHERE pinned = :pinned
			ORDER BY id
			LIMIT :size OFFSET :from
			""", nativeQuery = true)
	List<Compilation> findPageByPinned(@Param("pinned") Boolean pinned,
									   @Param("from") Integer from,
									   @Param("size") Integer size);

	@Query("""
			SELECT DISTINCT c FROM Compilation c
			LEFT JOIN FETCH c.events e
			LEFT JOIN FETCH e.category
			LEFT JOIN FETCH e.initiator
			WHERE c.id = :id
			""")
	Optional<Compilation> findFullById(@Param("id") Long id);
}
