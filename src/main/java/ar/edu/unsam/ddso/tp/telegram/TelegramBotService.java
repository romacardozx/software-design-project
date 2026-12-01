package ar.edu.unsam.ddso.tp.telegram;

import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.service.PieceSearchService;
import ar.edu.unsam.ddso.tp.service.TagService;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class TelegramBotService {

    private final PieceSearchService pieceSearchService;
    private final TagService tagService;
    private final TelegramBotProperties properties;

    public TelegramBotService(
            PieceSearchService pieceSearchService,
            TagService tagService,
            TelegramBotProperties properties) {
        this.pieceSearchService = pieceSearchService;
        this.tagService = tagService;
        this.properties = properties;
    }

    public String handleMessage(String rawText) {
        String trimmed = rawText.trim();
        if (trimmed.isEmpty()) {
            return helpText();
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("/start") || lower.startsWith("/help")) {
            return helpText();
        }
        if (lower.startsWith("/tags")) {
            String args = extractCommandArguments(trimmed);
            if (!args.isEmpty()) {
                return executeTagShortcutSearch(args);
            }
            return formatActiveTags();
        }
        if (lower.startsWith("/buscar") || lower.startsWith("/search")) {
            String args = extractCommandArguments(trimmed);
            return executeSearch(args);
        }
        return executeSearch(trimmed);
    }

    private String formatActiveTags() {
        List<TagResponseDTO> tags = tagService.listActive();
        if (tags.isEmpty()) {
            return "🏷️ No hay tags activos en el catálogo.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("🏷️ Tags activos (").append(tags.size()).append("):\n");
        for (TagResponseDTO tag : tags) {
            sb.append("• ").append(tag.name()).append("\n");
        }
        String firstTag = tags.getFirst().name();
        sb.append("\n💡 Cómo buscar por tag:\n")
                .append("• /buscar tag:")
                .append(firstTag)
                .append("\n• /buscar #")
                .append(firstTag)
                .append("\n• /tags ")
                .append(firstTag);
        if (tags.size() >= 2) {
            String secondTag = tags.get(1).name();
            sb.append("\n• /buscar tag:")
                    .append(firstTag)
                    .append(",")
                    .append(secondTag)
                    .append(" (exige ambos)");
        }
        return sb.toString();
    }

    private String executeTagShortcutSearch(String rawTags) {
        List<String> normalizedTokens = new ArrayList<>();
        for (String token : rawTags.trim().split("\\s+")) {
            String clean = token.startsWith("#") ? token.substring(1) : token;
            if (!clean.isEmpty()) {
                normalizedTokens.add("tag:" + clean);
            }
        }
        return executeSearch(String.join(" ", normalizedTokens));
    }

    private String executeSearch(String rawArgs) {
        try {
            ParsedQuery parsed = parseQuery(rawArgs);
            PageResponseDTO<PieceResponseDTO> result =
                    pieceSearchService.search(
                            parsed.criteria(), parsed.page(), properties.pageSize());
            return formatSearchResults(result);
        } catch (DomainException | DateTimeParseException ex) {
            String detail = ex.getMessage() != null ? ex.getMessage() : "parámetros inválidos";
            return "⚠️ Error en la búsqueda: " + detail + "\n\n" + helpText();
        }
    }

    private ParsedQuery parseQuery(String rawArgs) {
        String trimmed = rawArgs.trim();
        if (trimmed.isEmpty()) {
            PieceSearchCriteriaDTO empty =
                    new PieceSearchCriteriaDTO(null, null, null, null, List.of());
            return new ParsedQuery(empty, 0);
        }

        List<String> nameTokens = new ArrayList<>();
        List<String> descriptionTokens = new ArrayList<>();
        List<String> tags = new ArrayList<>();
        LocalDate fromDate = null;
        LocalDate toDate = null;
        int page = 0;

        for (String token : trimmed.split("\\s+")) {
            String lower = token.toLowerCase(Locale.ROOT);
            if (lower.startsWith("tag:")) {
                addCommaSeparated(tags, token.substring(4));
            } else if (lower.startsWith("tags:")) {
                addCommaSeparated(tags, token.substring(5));
            } else if (token.startsWith("#") && token.length() > 1) {
                addCommaSeparated(tags, token.substring(1));
            } else if (lower.startsWith("desde:")) {
                fromDate = LocalDate.parse(token.substring(6));
            } else if (lower.startsWith("hasta:")) {
                toDate = LocalDate.parse(token.substring(6));
            } else if (lower.startsWith("desc:")) {
                String value = token.substring(5);
                if (!value.isBlank()) {
                    descriptionTokens.add(value);
                }
            } else if (lower.startsWith("pag:") || lower.startsWith("page:")) {
                String rawPage = token.substring(token.indexOf(':') + 1);
                page = parseHumanPage(rawPage);
            } else {
                nameTokens.add(token);
            }
        }

        @Nullable String name = nameTokens.isEmpty() ? null : String.join(" ", nameTokens);
        @Nullable String description =
                descriptionTokens.isEmpty() ? null : String.join(" ", descriptionTokens);
        PieceSearchCriteriaDTO criteria =
                new PieceSearchCriteriaDTO(name, description, fromDate, toDate, tags);
        return new ParsedQuery(criteria, page);
    }

    private int parseHumanPage(String rawPage) {
        try {
            int oneBased = Integer.parseInt(rawPage);
            if (oneBased < 1) {
                throw new DomainException("Page number must be >= 1");
            }
            return oneBased - 1;
        } catch (NumberFormatException ex) {
            throw new DomainException("Invalid page number: " + rawPage);
        }
    }

    private void addCommaSeparated(List<String> target, String rawValues) {
        for (String part : rawValues.split(",")) {
            String clean = part.trim();
            if (!clean.isEmpty()) {
                target.add(clean);
            }
        }
    }

    private String formatSearchResults(PageResponseDTO<PieceResponseDTO> page) {
        if (page.content().isEmpty()) {
            return "🔍 No se encontraron piezas para esa búsqueda.\n"
                    + "Probá con /tags para ver los tags disponibles o /buscar para listar todo.";
        }

        StringBuilder sb = new StringBuilder();
        int displayPage = page.page() + 1;
        sb.append("📂 Resultados (")
                .append(page.totalElements())
                .append(") · Página ")
                .append(displayPage)
                .append("/")
                .append(page.totalPages())
                .append("\n\n");

        for (PieceResponseDTO piece : page.content()) {
            appendPiece(sb, piece);
        }

        if (displayPage < page.totalPages()) {
            sb.append("➡️ Siguiente página: agregá pag:").append(displayPage + 1);
        }
        return sb.toString().trim();
    }

    private void appendPiece(StringBuilder sb, PieceResponseDTO piece) {
        sb.append("📄 #")
                .append(piece.id())
                .append(" ")
                .append(piece.name())
                .append(" (")
                .append(piece.pieceDate())
                .append(")\n");
        if (piece.description() != null && !piece.description().isBlank()) {
            sb.append("  ").append(piece.description()).append("\n");
        }
        for (DigitizationResponseDTO dig : piece.digitizations()) {
            sb.append("  📎 ").append(dig.description()).append(": ").append(dig.url());
            if (!dig.tags().isEmpty()) {
                String tagList =
                        dig.tags().stream()
                                .map(TagResponseDTO::name)
                                .collect(Collectors.joining(", "));
                sb.append("\n     🏷️ ").append(tagList);
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    private String extractCommandArguments(String fullCommand) {
        int spaceIndex = fullCommand.indexOf(' ');
        return spaceIndex < 0 ? "" : fullCommand.substring(spaceIndex + 1).trim();
    }

    private String helpText() {
        return """
        📂 Archivo Digital — Bot de búsqueda

        Buscá piezas escribiendo texto libre o combinando filtros opcionales:

        📌 Comandos
        • /buscar — Lista las piezas (sin filtros trae las más recientes)
        • /tags — Muestra los tags disponibles del catálogo
        • /help — Muestra esta ayuda

        🏷️ Cómo buscar por tags
        • Un tag: /buscar tag:fotografia  (o  #fotografia)
        • Varios tags (exige todos): /buscar tag:fotografia,audio
        • Atajo directo: /tags fotografia

        🎛️ Otros filtros para /buscar
        • <texto> — busca en el nombre (ej: /buscar marcha)
        • desc:texto — busca en la descripción
        • desde:AAAA-MM-DD — fecha desde
        • hasta:AAAA-MM-DD — fecha hasta
        • pag:N — número de página (ej: pag:2)

        💡 Ejemplos listos para probar
        • /buscar
        • /buscar marcha
        • /buscar tag:fotografia
        • /buscar marcha tag:fotografia,audio desde:1980-01-01
        • /buscar pag:2\
        """;
    }

    private record ParsedQuery(PieceSearchCriteriaDTO criteria, int page) {}
}
