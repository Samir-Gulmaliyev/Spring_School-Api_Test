package az.iktex.organization.structure.testders.controller;

import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
public class CacheController {
    private static final List<String> REGIONS = List.of(
            "departments",
            "courses",
            "authors",
            "books",
            "author-books",
            "author-authorBooks",
            "book-authorBooks",
            "default-query-results-region",
            "default-update-timestamps-region"
    );

    private final EntityManagerFactory entityManagerFactory;

    public record CacheStatsResponse(
            long secondLevelCacheHitCount,
            long secondLevelCacheMissCount,
            long secondLevelCachePutCount,
            long queryCacheHitCount,
            long queryCacheMissCount,
            long queryCachePutCount,
            Map<String, RegionStats> regions
    ) {
        public record RegionStats(long hitCount, long missCount, long putCount) {}
    }

    @GetMapping("/stats")
    public ResponseEntity<CacheStatsResponse> getStats() {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics stats = sessionFactory.getStatistics();

        Map<String, CacheStatsResponse.RegionStats> regionMap = new LinkedHashMap<>();
        for (String region : REGIONS) {
            var regionStats = stats.getDomainDataRegionStatistics(region);
            if (regionStats != null) {
                regionMap.put(region, new CacheStatsResponse.RegionStats(
                        regionStats.getHitCount(),
                        regionStats.getMissCount(),
                        regionStats.getPutCount()
                ));
            }
        }

        CacheStatsResponse response = new CacheStatsResponse(
                stats.getSecondLevelCacheHitCount(),
                stats.getSecondLevelCacheMissCount(),
                stats.getSecondLevelCachePutCount(),
                stats.getQueryCacheHitCount(),
                stats.getQueryCacheMissCount(),
                stats.getQueryCachePutCount(),
                regionMap
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> evictAll() {
        entityManagerFactory.getCache().evictAll();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{region}")
    public ResponseEntity<Void> evictRegion(@PathVariable String region) {
        Class<?> entityClass = resolveEntityByRegion(region);
        if (entityClass != null) {
            entityManagerFactory.getCache().evict(entityClass);
        } else {
            entityManagerFactory.unwrap(SessionFactory.class).getCache().evictRegion(region);
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/stats")
    public ResponseEntity<Void> clearStats() {
        entityManagerFactory.unwrap(SessionFactory.class).getStatistics().clear();
        return ResponseEntity.noContent().build();
    }

    private Class<?> resolveEntityByRegion(String region) {
        return switch (region) {
            case "departments" -> az.iktex.organization.structure.testders.entity.Department.class;
            case "courses" -> az.iktex.organization.structure.testders.entity.Course.class;
            case "authors" -> az.iktex.organization.structure.testders.entity.Author.class;
            case "books" -> az.iktex.organization.structure.testders.entity.Book.class;
            case "author-books" -> az.iktex.organization.structure.testders.entity.AuthorBook.class;
            default -> null;
        };
    }
}
