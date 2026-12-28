package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO;

public interface IDashboardService {

    DashboardStatsVO getStats(Integer days);

    DashboardStatsVO getStats(String startDate, String endDate);
}
