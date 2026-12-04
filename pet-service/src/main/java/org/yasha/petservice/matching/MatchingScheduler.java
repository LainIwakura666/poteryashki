package org.yasha.petservice.matching;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.yasha.petservice.entity.PetAd;
import org.yasha.petservice.repository.PetAdRepository;
import org.yasha.petservice.service.MatchingService;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MatchingScheduler {

    private final PetAdRepository petAdRepository;
    private final MatchingService matchingService;

    @Scheduled(fixedDelayString = "PT5M")
    public void run() {
        List<PetAd> ads = petAdRepository.findAdsWithoutMatching(7);
        if (ads.isEmpty()) return;
        log.info("Matching job: {} new ads", ads.size());
        for (PetAd ad : ads) {
            try {
                matchingService.runForAd(ad);
            } catch (Exception e) {
                log.error("Matching failed for {}", ad.getId(), e);
            }
        }
    }
}