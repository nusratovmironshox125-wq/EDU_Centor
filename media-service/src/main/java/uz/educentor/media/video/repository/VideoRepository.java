package uz.educentor.media.video.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.media.video.entity.Video;

import java.util.List;
import java.util.UUID;

public interface VideoRepository extends JpaRepository<Video, UUID> {

    List<Video> findByGroupIdOrderByCreatedAtDesc(UUID groupId);
}
