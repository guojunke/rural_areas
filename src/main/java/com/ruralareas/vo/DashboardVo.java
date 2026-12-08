package com.ruralareas.vo;

import java.util.List;

/** 总览驾驶舱统计（GET /api/dashboard/overview）。 */
public class DashboardVo {

  private long projectCount;
  private long tenderCount;
  private long quantityCount;
  private int avgProgress;
  private List<ProjectProgress> projectProgress;
  /** 标段维度进度排行（界面以标段为最高维度时展示） */
  private List<TenderProgress> tenderProgress;
  private List<TypeDistribution> typeDistribution;
  private List<RecentActivity> recentActivities;
  private List<Todo> todos;

  public record ProjectProgress(Long projectId, String projectName, int progress,
      long quantityCount) {
  }

  public record TenderProgress(Long tenderId, String tenderName, int progress,
      long quantityCount) {
  }

  public record TypeDistribution(String type, String typeName, long count) {
  }

  public record RecentActivity(Long id, String title, String time, String source,
      String projectName, String tenderName) {
  }

  public record Todo(long id, String title, String description, String targetView, long count) {
  }

  public long getProjectCount() {
    return projectCount;
  }

  public void setProjectCount(long projectCount) {
    this.projectCount = projectCount;
  }

  public long getTenderCount() {
    return tenderCount;
  }

  public void setTenderCount(long tenderCount) {
    this.tenderCount = tenderCount;
  }

  public long getQuantityCount() {
    return quantityCount;
  }

  public void setQuantityCount(long quantityCount) {
    this.quantityCount = quantityCount;
  }

  public int getAvgProgress() {
    return avgProgress;
  }

  public void setAvgProgress(int avgProgress) {
    this.avgProgress = avgProgress;
  }

  public List<ProjectProgress> getProjectProgress() {
    return projectProgress;
  }

  public void setProjectProgress(List<ProjectProgress> projectProgress) {
    this.projectProgress = projectProgress;
  }

  public List<TenderProgress> getTenderProgress() {
    return tenderProgress;
  }

  public void setTenderProgress(List<TenderProgress> tenderProgress) {
    this.tenderProgress = tenderProgress;
  }

  public List<TypeDistribution> getTypeDistribution() {
    return typeDistribution;
  }

  public void setTypeDistribution(List<TypeDistribution> typeDistribution) {
    this.typeDistribution = typeDistribution;
  }

  public List<RecentActivity> getRecentActivities() {
    return recentActivities;
  }

  public void setRecentActivities(List<RecentActivity> recentActivities) {
    this.recentActivities = recentActivities;
  }

  public List<Todo> getTodos() {
    return todos;
  }

  public void setTodos(List<Todo> todos) {
    this.todos = todos;
  }
}
