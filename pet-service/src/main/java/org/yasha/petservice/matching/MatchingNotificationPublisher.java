package org.yasha.petservice.matching;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.common.event.MatchedAdPreview;
import org.yasha.common.event.MatchingFoundEvent;
import org.yasha.petservice.entity.MatchPair;
import org.yasha.petservice.entity.PetAd;
import org.yasha.petservice.repository.MatchPairRepository;
import org.yasha.petservice.repository.PetAdRepository;
import org.yasha.petservice.service.OutboxService;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class MatchingNotificationPublisher {

    private final MatchPairRepository matchPairRepository;
    private final PetAdRepository petAdRepository;
    private final OutboxService outboxService;

    /**
     * Раз в 30 секунд:
     * 1. Берём все пары, где notified_at IS NULL
     * 2. Группируем по source_ad_id (получатель = автор source)
     * 3. Формируем ОДНО событие на получателя (батч)
     * 4. Публикуем в outbox
     * 5. Ставим notified_at = now()
     */
    @Scheduled(fixedDelayString = "PT30S")
    @Transactional
    public void publishNotifications() {
        List<MatchPair> unnotified = matchPairRepository.findUnnotified();
        if (unnotified.isEmpty()) return;

        Map<UUID, List<MatchPair>> bySource = unnotified.stream()
                .collect(Collectors.groupingBy(MatchPair::getSourceAdId));

        int sent = 0;
        for (Map.Entry<UUID, List<MatchPair>> entry : bySource.entrySet()) {
            UUID sourceAdId = entry.getKey();
            List<MatchPair> pairs = entry.getValue();

            PetAd sourceAd = petAdRepository.findById(sourceAdId).orElse(null);
            if (sourceAd == null) {
                // объявление удалено — помечаем пары обработанными, чтобы не зацикливаться
                pairs.forEach(p -> p.setNotifiedAt(OffsetDateTime.now()));
                matchPairRepository.saveAll(pairs);
                continue;
            }

            // Собираем превью для matched-объявлений, отсекая удалённые
            List<MatchedAdPreview> previews = new ArrayList<>();
            for (MatchPair pair : pairs) {
                petAdRepository.findById(pair.getMatchedAdId()).ifPresent(m -> previews.add(
                        new MatchedAdPreview(
                                m.getId(),
                                m.getSpecies().name(),
                                m.getBreed(),
                                m.getColor(),
                                m.getAddressText(),
                                pair.getScore().doubleValue()
                        )
                ));
            }

            if (previews.isEmpty()) {
                pairs.forEach(p -> p.setNotifiedAt(OffsetDateTime.now()));
                matchPairRepository.saveAll(pairs);
                continue;
            }

            // Топ-3 по score (анти-спам)
            List<MatchedAdPreview> top3 = previews.stream()
                    .sorted(Comparator.comparingDouble(MatchedAdPreview::score).reversed())
                    .limit(3)
                    .toList();

            MatchingFoundEvent event = new MatchingFoundEvent(
                    UUID.randomUUID(),
                    sourceAd.getAuthorId(),
                    top3
            );
            outboxService.save("MatchPair", sourceAdId, "matching.found", event);

            OffsetDateTime now = OffsetDateTime.now();
            pairs.forEach(p -> p.setNotifiedAt(now));
            matchPairRepository.saveAll(pairs);
            sent++;
        }
        log.info("Matching notification: {} recipients queued", sent);
    }
}