package com.team.auction.dao;

import java.nio.file.Path;

/** DAO khung cho lưu và tải dữ liệu bằng Java Serialization. */
public class SerializationDao {
  /** Lưu một đối tượng vào tệp. */
  public void save(Path path, Object data) {
    throw new UnsupportedOperationException("TODO");
  }

  /** Tải một đối tượng từ tệp. */
  public Object load(Path path) {
    throw new UnsupportedOperationException("TODO");
  }
}
