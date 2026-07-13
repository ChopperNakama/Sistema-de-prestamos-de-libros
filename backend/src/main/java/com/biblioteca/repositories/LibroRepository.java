package com.biblioteca.repositories;
import com.biblioteca.models.*;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LibroRepository extends JpaRepository<Libro, Integer> {
    List<Libro> findByCategoriaContainingIgnoreCaseOrderByTituloAsc(String categoria);
    List<Libro> findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrCategoriaContainingIgnoreCaseOrderByTituloAsc(
            String titulo,
            String autor,
            String categoria
    );

    @Query(value = """
        SELECT l.id_libro,
               COUNT(e.id_ejemplar) AS copias_totales,
               SUM(CASE WHEN UPPER(COALESCE(e.estado, 'DISPONIBLE')) = 'DISPONIBLE' THEN 1 ELSE 0 END) AS copias_disponibles
        FROM libro l
        LEFT JOIN ejemplar e ON e.id_libro = l.id_libro AND e.estado NOT IN ('DAÑADO', 'PERDIDO')
        WHERE l.id_libro IN (?1)
        GROUP BY l.id_libro
    """, nativeQuery = true)
    List<Object[]> findBookStatsBatch(List<Integer> ids);
}

