package ar.edu.unsam.ddso.tp.repository;

import ar.edu.unsam.ddso.tp.model.Tag;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TagRepository extends JpaRepository<Tag, Long> {

    List<Tag> findByDeletedAtIsNullOrderByNameAsc();

    List<Tag> findAllByOrderByNameAsc();

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    long countByDeletedAtIsNull();

    @org.springframework.data.jpa.repository.Query(
            "SELECT t.name, COUNT(d.id) FROM Digitization d JOIN d.tags t "
                    + "GROUP BY t.name ORDER BY COUNT(d.id) DESC")
    List<Object[]> findTopTagUsage();
}
