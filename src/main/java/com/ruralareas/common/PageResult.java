package com.ruralareas.common;

import java.util.List;

/**
 * 分页载荷，字段名对齐 pc 的 res.data.dataList / res.data.total。
 */
public class PageResult<T> {

  private List<T> dataList;
  private long total;

  public PageResult() {
  }

  public PageResult(List<T> dataList, long total) {
    this.dataList = dataList;
    this.total = total;
  }

  public List<T> getDataList() {
    return dataList;
  }

  public void setDataList(List<T> dataList) {
    this.dataList = dataList;
  }

  public long getTotal() {
    return total;
  }

  public void setTotal(long total) {
    this.total = total;
  }
}
