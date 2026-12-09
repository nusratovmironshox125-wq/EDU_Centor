package uz.educentor.insight.dashboard.service;

import uz.educentor.insight.dashboard.dto.AdminDashboard;
import uz.educentor.insight.dashboard.dto.TeacherDashboard;
import uz.educentor.insight.stats.dto.StudentStats;

import java.util.UUID;

public interface DashboardService {

    AdminDashboard admin();

    TeacherDashboard teacher();

    StudentStats student();

    /** Linked parent only. */
    StudentStats parent(UUID studentId);
}
