package com.ruralareas.support;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 九类工程的进度项字典（契约 2.5），从 pc 前端 updateRate 的 typeObj 逐项对齐。
 * key 去掉 newKey 的 New 后缀；dayNum / totalNum 均按百分比保存，单位统一为 %。
 */
public final class ProcessItemDict {

  public static final String WELL = "WELL";
  public static final String ROAD = "ROAD";
  public static final String BRIDGE = "BRIDGE";
  public static final String DAM = "DAM";
  public static final String POOL = "POOL";
  public static final String GREEN = "GREEN";
  public static final String ELEC = "ELEC";
  public static final String SMART = "SMART";
  public static final String OTHER = "OTHER";

  public record ProcessItem(String key, String label, String unit) {
  }

  private static final Map<String, String> TYPE_NAMES = buildTypeNames();
  private static final Map<String, List<ProcessItem>> ITEMS = buildItems();
  private static final Map<String, String> PROCESS_NAMES = Map.of(
      WELL, "wellProcess", ROAD, "roadProcess", BRIDGE, "bridgeProcess",
      DAM, "damProcess", POOL, "poolProcess", GREEN, "greenProcess",
      ELEC, "elecProcess", SMART, "smartProcess", OTHER, "otherProcess");

  private ProcessItemDict() {
  }

  public static Map<String, String> typeNames() {
    return TYPE_NAMES;
  }

  public static String typeNameOf(String type) {
    return TYPE_NAMES.get(normalize(type));
  }

  public static List<ProcessItem> itemsOf(String type) {
    return ITEMS.get(normalize(type));
  }

  public static String processNameOf(String type) {
    return PROCESS_NAMES.get(normalize(type));
  }

  public static boolean isKnown(String type) {
    return type != null && TYPE_NAMES.containsKey(type.trim().toUpperCase());
  }

  private static String normalize(String type) {
    if (type == null) {
      return OTHER;
    }
    String code = type.trim().toUpperCase();
    return TYPE_NAMES.containsKey(code) ? code : OTHER;
  }

  private static Map<String, String> buildTypeNames() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(WELL, "井");
    names.put(ROAD, "路");
    names.put(BRIDGE, "桥");
    names.put(DAM, "坝");
    names.put(POOL, "塘");
    names.put(GREEN, "绿化");
    names.put(ELEC, "电");
    names.put(SMART, "智能");
    names.put(OTHER, "其他");
    return Collections.unmodifiableMap(names);
  }

  private static Map<String, List<ProcessItem>> buildItems() {
    Map<String, List<ProcessItem>> items = new LinkedHashMap<>();
    items.put(WELL, List.of(
        new ProcessItem("borehole", "钻井", "%"),
        new ProcessItem("tubing", "井管", "%"),
        new ProcessItem("wellbay", "井台", "%"),
        new ProcessItem("pump", "水泵", "%"),
        new ProcessItem("ditch", "挖沟", "%"),
        new ProcessItem("dischargingTube", "管道敷设", "%"),
        new ProcessItem("watergap", "隐形出水口", "%")));
    items.put(ROAD, List.of(
        new ProcessItem("brace", "清基", "%"),
        new ProcessItem("packing", "垫层", "%"),
        new ProcessItem("roadbed", "路面", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(BRIDGE, List.of(
        new ProcessItem("excavation", "基坑", "%"),
        new ProcessItem("packing", "垫层", "%"),
        new ProcessItem("pier", "桥墩", "%"),
        new ProcessItem("abutment", "台帽", "%"),
        new ProcessItem("deck", "桥面", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(DAM, List.of(
        new ProcessItem("excavation", "开挖", "%"),
        new ProcessItem("base", "浇筑", "%"),
        new ProcessItem("dambody", "坝体", "%"),
        new ProcessItem("revetment", "护坡", "%"),
        new ProcessItem("stepLadder", "步梯", "%"),
        new ProcessItem("desilt", "清淤", "%")));
    items.put(POOL, List.of(
        new ProcessItem("start", "开挖", "%"),
        new ProcessItem("watergap", "进出水口", "%"),
        new ProcessItem("stepLadder", "步梯", "%"),
        new ProcessItem("fence", "围栏", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(GREEN, List.of(
        new ProcessItem("ligustrumLucidum", "大叶女贞", "%"),
        new ProcessItem("willow", "柳树", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(ELEC, List.of(
        new ProcessItem("pole", "线杆", "%"),
        new ProcessItem("ditch", "挖沟", "%"),
        new ProcessItem("layCable", "铺设电缆", "%"),
        new ProcessItem("transformer", "变压器", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(SMART, List.of(
        new ProcessItem("jb", "井堡", "%"),
        new ProcessItem("device", "设备", "%"),
        new ProcessItem("end", "收尾", "%")));
    items.put(OTHER, List.of(new ProcessItem("curr", "进度", "%")));
    return Collections.unmodifiableMap(items);
  }
}
