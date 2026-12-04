package org.yasha.petservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.petservice.entity.PetAd;
import org.yasha.petservice.repository.MatchPairRepository;
import org.yasha.petservice.repository.PetAdRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchingService {

    private final PetAdRepository petAdRepository;
    private final MatchPairRepository matchPairRepository;

    @Transactional
    public int runForAd(PetAd source) {
        List<PetAd> candidates = petAdRepository.findSimilarCandidates(
                source.getId(), source.getAuthorId(), source.getAdType().name(),
                source.getSpecies().name(), 10_000);
        int created = 0;
        for (PetAd c : candidates) {
            double score = score(source, c);
            if (score < 40) continue;
            matchPairRepository.insertIfAbsent(source.getId(), c.getId(), score);
            matchPairRepository.insertIfAbsent(c.getId(), source.getId(), score);
            created++;
        }
        return created;
    }

    private double score(PetAd a, PetAd b) {
        double s = 0;
        if (a.getSpecies() == b.getSpecies()) s += 40;
        if (a.getBreed() != null && a.getBreed().equals(b.getBreed())) s += 20;
        if (a.getColor() != null && a.getColor().equalsIgnoreCase(b.getColor())) s += 15;
        if (a.getLocation() != null && b.getLocation() != null) {
            double meters = a.getLocation().distance(b.getLocation()) * 111_000;
            if (meters < 1000) s += 15;
            else if (meters < 5000) s += 10;
            else if (meters < 10000) s += 5;
        }
        return Math.min(s, 100);
    }
}