package uz.educentor.insight.video.service;

import uz.educentor.insight.video.dto.VideoCompletedFact;
import uz.educentor.insight.video.dto.VideoEngagementRow;
import uz.educentor.insight.video.dto.VideoWatchedFact;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface VideoInsightService {

    void applyWatched(VideoWatchedFact fact);

    void applyCompleted(VideoCompletedFact fact);

    /** Keyed by student id, then group id. */
    Map<UUID, Map<UUID, VideoEngagementRow>> ofGroups(Collection<UUID> groupIds);

    boolean groupHasActivity(UUID groupId);
}
