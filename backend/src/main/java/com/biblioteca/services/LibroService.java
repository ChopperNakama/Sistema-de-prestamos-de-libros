package com.biblioteca.services;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import java.math.BigDecimal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.biblioteca.services.StringUtils.blankToNull;
import static com.biblioteca.services.StringUtils.nullSafe;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LibroService {
    private static final int COVER_WIDTH = 320;
    private static final int COVER_HEIGHT = 440;
    private static final Path COVER_DIRECTORY = Path.of("uploads", "book-covers");

    private final LibroRepository libroRepository;
    private final JdbcTemplate jdbcTemplate;

    public LibroService(LibroRepository libroRepository, JdbcTemplate jdbcTemplate) {
        this.libroRepository = libroRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<LibroResponse> list(String search, String categoria, Boolean onlyAvailable) {
        List<Libro> books;
        if (search != null && !search.isBlank()) {
            books = libroRepository.findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrCategoriaContainingIgnoreCaseOrderByTituloAsc(
                    search.trim(),
                    search.trim(),
                    search.trim()
            );
        } else if (categoria != null && !categoria.isBlank()) {
            books = libroRepository.findByCategoriaContainingIgnoreCaseOrderByTituloAsc(categoria.trim());
        } else {
            books = libroRepository.findAll()
                    .stream()
                    .sorted((first, second) -> nullSafe(first.getTitulo()).compareToIgnoreCase(nullSafe(second.getTitulo())))
                    .toList();
        }

        Map<Integer, long[]> statsBatch = loadStatsBatch(books);
        return books
                .stream()
                .map(book -> toResponse(book, statsBatch.get(book.getIdLibro())))
                .filter(book -> !Boolean.TRUE.equals(onlyAvailable) || book.isDisponible())
                .toList();
    }

    public Page<LibroResponse> listPaginated(String search, String categoria, Boolean onlyAvailable, Pageable pageable) {
        List<Libro> books;
        if (search != null && !search.isBlank()) {
            books = libroRepository.findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrCategoriaContainingIgnoreCaseOrderByTituloAsc(
                    search.trim(), search.trim(), search.trim()
            );
        } else if (categoria != null && !categoria.isBlank()) {
            books = libroRepository.findByCategoriaContainingIgnoreCaseOrderByTituloAsc(categoria.trim());
        } else {
            books = libroRepository.findAll().stream()
                    .sorted((first, second) -> nullSafe(first.getTitulo()).compareToIgnoreCase(nullSafe(second.getTitulo())))
                    .toList();
        }

        Map<Integer, long[]> statsBatch = loadStatsBatch(books);
        List<LibroResponse> responses = books.stream()
                .map(book -> toResponse(book, statsBatch.get(book.getIdLibro())))
                .filter(book -> !Boolean.TRUE.equals(onlyAvailable) || book.isDisponible())
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();

        return new PageImpl<>(responses, pageable, books.size());
    }

    private Map<Integer, long[]> loadStatsBatch(List<Libro> books) {
        List<Integer> ids = books.stream().map(Libro::getIdLibro).toList();
        List<Object[]> stats = libroRepository.findBookStatsBatch(ids);
        return stats.stream().collect(Collectors.toMap(
                row -> ((Number) row[0]).intValue(),
                row -> new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()}
        ));
    }

    private String findFirstBarcode(Integer idLibro) {
        return jdbcTemplate.query(
                "SELECT codigo_barras FROM ejemplar WHERE id_libro = ? AND UPPER(COALESCE(estado, 'DISPONIBLE')) = 'DISPONIBLE' ORDER BY id_ejemplar LIMIT 1",
                rs -> rs.next() ? rs.getString("codigo_barras") : null,
                idLibro
        );
    }

    public LibroResponse create(LibroRequest request) {
        validate(request);
        Libro libro = new Libro();
        copy(request, libro);
        return toResponse(libroRepository.save(libro));
    }

    public LibroResponse update(Integer id, LibroRequest request) {
        validate(request);
        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el libro seleccionado."));
        copy(request, libro);
        return toResponse(libroRepository.save(libro));
    }

    public void delete(Integer id) {
        if (!libroRepository.existsById(id)) {
            throw new IllegalArgumentException("No existe el libro seleccionado.");
        }
        libroRepository.deleteById(id);
    }

    public String uploadCover(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Selecciona una imagen para la portada.");
        }

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png"))) {
            throw new IllegalArgumentException("La portada debe estar en formato JPG o PNG.");
        }

        try {
            BufferedImage source = ImageIO.read(file.getInputStream());
            if (source == null) {
                throw new IllegalArgumentException("No se pudo leer la imagen seleccionada.");
            }

            Files.createDirectories(COVER_DIRECTORY);
            String filename = UUID.randomUUID() + ".jpg";
            Path target = COVER_DIRECTORY.resolve(filename);

            BufferedImage normalized = normalizeCover(source);
            ImageIO.write(normalized, "jpg", target.toFile());

            return "/uploads/book-covers/" + filename;
        } catch (IOException exception) {
            throw new IllegalArgumentException("No se pudo guardar la portada del libro.");
        }
    }

    private void validate(LibroRequest request) {
        if (request == null || request.getTitulo() == null || request.getTitulo().isBlank()) {
            throw new IllegalArgumentException("El titulo del libro es obligatorio.");
        }
    }

    private void copy(LibroRequest request, Libro libro) {
        libro.setTitulo(request.getTitulo().trim());
        libro.setAutor(blankToNull(request.getAutor()));
        libro.setEditorial(blankToNull(request.getEditorial()));
        libro.setAnio(request.getAnio());
        libro.setIsbn(blankToNull(request.getIsbn()));
        libro.setCategoria(blankToNull(request.getCategoria()));
        libro.setImagenUrl(blankToNull(request.getImagenUrl()));
        libro.setPrecio(validatePrecio(request.getPrecio()));
    }

    private BigDecimal validatePrecio(BigDecimal precio) {
        if (precio == null) {
            return BigDecimal.ZERO;
        }
        if (precio.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El precio del libro no puede ser negativo.");
        }
        return precio;
    }

    @Transactional
    public LibroResponse addEjemplares(Integer idLibro, EjemplarRequest request) {
        Libro libro = libroRepository.findById(idLibro)
                .orElseThrow(() -> new IllegalArgumentException("No existe el libro seleccionado."));
        String codigoBarras = blankToNull(request == null ? null : request.getCodigoBarras());

        String ubicacion = blankToNull(request == null ? null : request.getUbicacion());
        if (ubicacion == null) {
            ubicacion = "Sala principal";
        }

        if (codigoBarras == null) {
            throw new IllegalArgumentException("Ingresa el codigo de barras del ejemplar.");
        }

        Integer repeated = jdbcTemplate.query(
                "SELECT id_ejemplar FROM ejemplar WHERE codigo_barras = ? LIMIT 1",
                rs -> rs.next() ? rs.getInt("id_ejemplar") : null,
                codigoBarras
        );
        if (repeated != null) {
            throw new IllegalArgumentException("Ya existe un ejemplar con ese codigo de barras.");
        }

        jdbcTemplate.update(
                "INSERT INTO ejemplar (id_libro, codigo_barras, estado, ubicacion) VALUES (?, ?, ?, ?)",
                idLibro,
                codigoBarras,
                "DISPONIBLE",
                ubicacion
        );

        return toResponse(libro);
    }

    public List<EjemplarResponse> listEjemplares(Integer idLibro) {
        if (!libroRepository.existsById(idLibro)) {
            throw new IllegalArgumentException("No existe el libro seleccionado.");
        }

        return jdbcTemplate.query(
                "SELECT id_ejemplar, id_libro, codigo_barras, estado, ubicacion FROM ejemplar WHERE id_libro = ? ORDER BY id_ejemplar",
                (rs, rowNum) -> new EjemplarResponse(
                        rs.getInt("id_ejemplar"),
                        rs.getInt("id_libro"),
                        rs.getString("codigo_barras"),
                        rs.getString("estado"),
                        rs.getString("ubicacion")
                ),
                idLibro
        );
    }

    @Transactional
    public EjemplarResponse updateEjemplar(Integer idLibro, Integer idEjemplar, EjemplarRequest request) {
        if (!libroRepository.existsById(idLibro)) {
            throw new IllegalArgumentException("No existe el libro seleccionado.");
        }

        EjemplarResponse current = findEjemplar(idLibro, idEjemplar);
        String codigoBarras = blankToNull(request == null ? null : request.getCodigoBarras());
        String estado = blankToNull(request == null ? null : request.getEstado());
        String ubicacion = blankToNull(request == null ? null : request.getUbicacion());

        if (codigoBarras == null) {
            throw new IllegalArgumentException("Ingresa el codigo de barras del ejemplar.");
        }

        if (estado == null) {
            estado = current.getEstado();
        }

        estado = estado.toUpperCase();
        if (!List.of("DISPONIBLE", "PRESTADO", "RESERVADO", "DAÑADO", "PERDIDO", "MANTENIMIENTO").contains(estado)) {
            throw new IllegalArgumentException("Selecciona un estado valido para el ejemplar.");
        }

        if (ubicacion == null) {
            ubicacion = "Sala principal";
        }

        Integer repeated = jdbcTemplate.query(
                "SELECT id_ejemplar FROM ejemplar WHERE codigo_barras = ? AND id_ejemplar <> ? LIMIT 1",
                rs -> rs.next() ? rs.getInt("id_ejemplar") : null,
                codigoBarras,
                idEjemplar
        );
        if (repeated != null) {
            throw new IllegalArgumentException("Ya existe otro ejemplar con ese codigo de barras.");
        }

        jdbcTemplate.update(
                "UPDATE ejemplar SET codigo_barras = ?, estado = ?, ubicacion = ? WHERE id_libro = ? AND id_ejemplar = ?",
                codigoBarras,
                estado,
                ubicacion,
                idLibro,
                idEjemplar
        );

        return findEjemplar(idLibro, idEjemplar);
    }

    private EjemplarResponse findEjemplar(Integer idLibro, Integer idEjemplar) {
        return jdbcTemplate.query(
                "SELECT id_ejemplar, id_libro, codigo_barras, estado, ubicacion FROM ejemplar WHERE id_libro = ? AND id_ejemplar = ?",
                rs -> {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("No existe el ejemplar seleccionado para este libro.");
                    }
                    return new EjemplarResponse(
                            rs.getInt("id_ejemplar"),
                            rs.getInt("id_libro"),
                            rs.getString("codigo_barras"),
                            rs.getString("estado"),
                            rs.getString("ubicacion")
                    );
                },
                idLibro,
                idEjemplar
        );
    }

    private LibroResponse toResponse(Libro libro) {
        return toResponse(libro, null);
    }

    private LibroResponse toResponse(Libro libro, long[] stats) {
        long copiasTotales;
        long copiasDisponibles;
        if (stats != null) {
            copiasTotales = stats[0];
            copiasDisponibles = stats[1];
        } else {
            Long total = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ejemplar WHERE id_libro = ? AND estado NOT IN ('DAÑADO', 'PERDIDO')",
                    Long.class,
                    libro.getIdLibro()
            );
            copiasTotales = total == null ? 0 : total;
            Long disponibles = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ejemplar WHERE id_libro = ? AND UPPER(COALESCE(estado, 'DISPONIBLE')) = 'DISPONIBLE'",
                    Long.class,
                    libro.getIdLibro()
            );
            copiasDisponibles = disponibles == null ? 0 : disponibles;
        }
        String codigoBarrasDisponible = findFirstBarcode(libro.getIdLibro());
        return new LibroResponse(
                libro,
                copiasTotales,
                copiasDisponibles,
                codigoBarrasDisponible
        );
    }

    private BufferedImage normalizeCover(BufferedImage source) {
        BufferedImage target = new BufferedImage(COVER_WIDTH, COVER_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();

        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, COVER_WIDTH, COVER_HEIGHT);

        double sourceRatio = source.getWidth() / (double) source.getHeight();
        double targetRatio = COVER_WIDTH / (double) COVER_HEIGHT;
        int drawWidth = COVER_WIDTH;
        int drawHeight = COVER_HEIGHT;

        if (sourceRatio > targetRatio) {
            drawHeight = (int) Math.round(COVER_WIDTH / sourceRatio);
        } else {
            drawWidth = (int) Math.round(COVER_HEIGHT * sourceRatio);
        }

        int x = (COVER_WIDTH - drawWidth) / 2;
        int y = (COVER_HEIGHT - drawHeight) / 2;
        graphics.drawImage(source, x, y, drawWidth, drawHeight, null);
        graphics.dispose();

        return target;
    }
}

