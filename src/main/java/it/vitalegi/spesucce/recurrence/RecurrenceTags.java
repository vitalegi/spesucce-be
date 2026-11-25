package it.vitalegi.spesucce.recurrence;

import it.vitalegi.spesucce.entry.Entry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Tag delle ricorrenze, per completare le occorrenze calcolate e le ricorrenze stesse. */
@ApplicationScoped
public class RecurrenceTags {

    @Inject
    RecurrenceMapper mapper;

    public Map<Long, List<Long>> byRecurrence(Collection<Long> recurrenceIds) {
        if (recurrenceIds.isEmpty()) {
            return Map.of();
        }
        return mapper.findTags(recurrenceIds.stream().distinct().toList()).stream()
                .collect(Collectors.groupingBy(RecurrenceTag::getRecurrenceId,
                        Collectors.mapping(RecurrenceTag::getTagId, Collectors.toList())));
    }

    /** Imposta i tag delle occorrenze (entry con {@code recurrenceId}) a partire dalla loro ricorrenza. */
    public void fill(List<Entry> occurrences) {
        Map<Long, List<Long>> tags = byRecurrence(occurrences.stream().map(Entry::getRecurrenceId).toList());
        occurrences.forEach(o -> o.setTagIds(tags.getOrDefault(o.getRecurrenceId(), List.of())));
    }
}
