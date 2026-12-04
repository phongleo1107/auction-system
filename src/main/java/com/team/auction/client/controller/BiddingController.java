package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

/**
 * Mục tiêu: Điều khiển màn hình Phòng đấu giá chi tiết (bidding.fxml).
 * Lý do: Hiển thị thông tin sản phẩm, giá, đếm ngược, đặt giá thủ công/Auto-Bid, biểu đồ LineChart và lịch sử bid.
 * Triển khai: Tải dữ liệu bất đồng bộ qua ClientModel và cập nhật mọi thành phần UI bằng Platform.runLater.
 */
public class BiddingController {

  protected static final String PUSH_BID_PLACED = "BID_PLACED";
  protected static final String PUSH_AUCTION_EXTENDED = "AUCTION_EXTENDED";
  protected static final String PUSH_AUCTION_CLOSED = "AUCTION_CLOSED";
  protected static final long RESPONSE_TIMEOUT_MS = 5000L;
  protected static final BigDecimal FORFEIT_PENALTY_RATE = new BigDecimal("0.40");
  protected static final long AUTO_PAY_WINDOW_SECONDS = 300L;
  protected static final DateTimeFormatter CHART_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

  @FXML protected Label statusBadgeLabel;
  @FXML protected Label countdownLabel;

  @FXML protected ImageView itemImageView;
  @FXML protected Label itemNameLabel;
  @FXML protected Label categoryLabel;
  @FXML protected Label descriptionLabel;
  @FXML protected Label sellerLabel;
  @FXML protected Label startingPriceLabel;
  @FXML protected Label currentPriceLabel;
  @FXML protected Label minIncrementLabel;
  @FXML protected Label bidCountLabel;
  @FXML protected Label leaderLabel;

  @FXML protected VBox winnerBannerBox;
  @FXML protected Label winnerPayAmountLabel;
  @FXML protected Label winnerPenaltyLabel;
  @FXML protected Label winnerCountdownLabel;
  @FXML protected Button payNowButton;
  @FXML protected Button forfeitButton;

  @FXML protected TextField bidAmountField;
  @FXML protected Button placeBidButton;
  @FXML protected Label bidMessageLabel;

  @FXML protected TextField autoBidMaxField;
  @FXML protected TextField autoBidStepField;
  @FXML protected Button setAutoBidButton;
  @FXML protected Button cancelAutoBidButton;
  @FXML protected Label autoBidMessageLabel;

  @FXML protected LineChart<String, Number> priceChart;
  @FXML protected CategoryAxis timeAxis;
  @FXML protected NumberAxis priceAxis;
  @FXML protected ListView<String> bidHistoryListView;

  protected String auctionId;
  protected String sellerId;
  protected String sellerUsername;
  protected String currentStatus = "RUNNING";
  protected BigDecimal startingPrice = BigDecimal.ZERO;
  protected BigDecimal currentPrice = BigDecimal.ZERO;
  protected BigDecimal minIncrement = BigDecimal.ZERO;
  protected int bidCount;
  protected String currentWinner;
  protected LocalDateTime endTime;
  protected Timeline countdownTimeline;
  protected XYChart.Series<String, Number> priceSeries;
  protected LocalDateTime autoPayDeadline;
  protected boolean paymentSettled;

  /**
   * Mục tiêu: Khởi tạo màn hình Phòng đấu giá, gắn bộ định dạng tiền và tải chi tiết phiên từ Server.
   * Lý do: Hiển thị ngay dữ liệu thật của phiên đang được chọn trên ClientModel.
   * Triển khai: Gắn MoneyInputFormatter cho các ô tiền và gọi loadAuctionDetailAsync().
   */
  @FXML
  public void initialize() {
    MoneyInputFormatter.attach(bidAmountField);
    MoneyInputFormatter.attach(autoBidMaxField);
    MoneyInputFormatter.attach(autoBidStepField);
    this.auctionId = ClientModel.getInstance().getSelectedAuctionId();
    initPriceChart();
    registerRealtimePushHandlers();
    startCountdownTimer();
    loadAuctionDetailAsync();
    loadBidHistoryAsync();
  }

  /**
   * Mục tiêu: Đăng ký lắng nghe 3 sự kiện PUSH realtime (BID_PLACED, AUCTION_EXTENDED, AUCTION_CLOSED) từ Server.
   * Lý do: Cập nhật ngay lập tức giá mới, biểu đồ LineChart, đồng hồ Anti-Sniping và trạng thái đóng phiên.
   * Triển khai: Đăng ký Consumer<Response> trên ClientModel theo đúng tên action từ AuctionEventManager.
   */
  protected void registerRealtimePushHandlers() {
    ClientModel model = ClientModel.getInstance();
    model.registerPushHandler(PUSH_BID_PLACED, this::onBidPlacedPush);
    model.registerPushHandler(PUSH_AUCTION_EXTENDED, this::onAuctionExtendedPush);
    model.registerPushHandler(PUSH_AUCTION_CLOSED, this::onAuctionClosedPush);
  }

  /** Hủy đăng ký các hàm lắng nghe PUSH khi người dùng rời khỏi phòng đấu giá. */
  protected void unregisterRealtimePushHandlers() {
    ClientModel model = ClientModel.getInstance();
    model.unregisterPushHandler(PUSH_BID_PLACED);
    model.unregisterPushHandler(PUSH_AUCTION_EXTENDED);
    model.unregisterPushHandler(PUSH_AUCTION_CLOSED);
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy BID_PLACED từ Server để cập nhật giá, người dẫn đầu, biểu đồ và lịch sử.
   * Lý do: Mọi Client đang xem cùng phiên đều thấy giá mới ngay lập tức trên JavaFX Application Thread.
   * Triển khai: Đối chiếu auctionId, cập nhật state, gọi appendChartPoint, prependBidHistoryEntry và cập nhật Label qua Platform.runLater.
   */
  protected void onBidPlacedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }

    BigDecimal newPrice = readBigDecimal(data, "currentPrice", "amount");
    BigDecimal bidAmount = readBigDecimal(data, "amount", "currentPrice");
    String bidder = readString(data, "bidderName", "bidderUsername", "bidderId");
    int totalBids = readInt(data, "totalBids", "bidCount");
    String timeLabel = formatTimeLabel(readString(data, "bidTime", "timestamp"));

    if (newPrice.compareTo(BigDecimal.ZERO) > 0) {
      this.currentPrice = newPrice;
    }
    if (!bidder.isBlank()) {
      this.currentWinner = bidder;
    }
    this.bidCount = totalBids > 0 ? totalBids : this.bidCount + 1;

    Platform.runLater(() -> {
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(this.currentPrice));
      }
      if (bidCountLabel != null) {
        bidCountLabel.setText(String.valueOf(this.bidCount));
      }
      if (leaderLabel != null && !this.currentWinner.isBlank()) {
        leaderLabel.setText(this.currentWinner);
      }
    });

    appendChartPoint(timeLabel, bidAmount.compareTo(BigDecimal.ZERO) > 0 ? bidAmount : this.currentPrice);
    prependBidHistoryEntry(timeLabel, bidder, bidAmount.compareTo(BigDecimal.ZERO) > 0 ? bidAmount : this.currentPrice);
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy AUCTION_EXTENDED khi phiên được gia hạn thời gian (Anti-Sniping).
   * Lý do: Đồng bộ lại mốc endTime trên đồng hồ đếm ngược ngay lập tức.
   * Triển khai: Parse newEndTime, cập nhật endTime, gọi updateStatusBadgeAndCountdown() và thông báo cho người dùng.
   */
  protected void onAuctionExtendedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }
    String newEndRaw = readString(data, "newEndTime", "endTime");
    if (!newEndRaw.isBlank()) {
      try {
        this.endTime = LocalDateTime.parse(newEndRaw);
        updateStatusBadgeAndCountdown();
        setLabelMessage(bidMessageLabel, "Phiên đấu giá vừa được gia hạn thêm thời gian!", false);
      } catch (Exception ignored) {
        // Bỏ qua nếu định dạng thời gian không hợp lệ
      }
    }
  }

  /**
   * Mục tiêu: Xử lý sự kiện đẩy AUCTION_CLOSED khi phiên đấu giá kết thúc hoặc bị đóng.
   * Lý do: Khóa thao tác đặt giá, cập nhật trạng thái/người thắng và bật banner thắng phiên nếu khớp user hiện tại.
   * Triển khai: Cập nhật currentStatus, currentWinner, currentPrice rồi gọi updateStatusBadgeAndCountdown().
   */
  protected void onAuctionClosedPush(Response res) {
    if (res == null || !(res.getData() instanceof Map<?, ?> data)) {
      return;
    }
    String pushAuctionId = readString(data, "auctionId");
    if (auctionId != null && !auctionId.isBlank() && !auctionId.equals(pushAuctionId)) {
      return;
    }
    String status = readString(data, "status");
    this.currentStatus = status.isBlank() ? "FINISHED" : status;

    String winner = readString(data, "winnerName", "winnerId");
    if (!winner.isBlank()) {
      this.currentWinner = winner;
    }
    BigDecimal finalPrice = readBigDecimal(data, "auctionPrice", "currentPrice");
    if (finalPrice.compareTo(BigDecimal.ZERO) > 0) {
      this.currentPrice = finalPrice;
    }

    Platform.runLater(() -> {
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(this.currentPrice));
      }
      if (leaderLabel != null && !this.currentWinner.isBlank()) {
        leaderLabel.setText(this.currentWinner);
      }
    });
    updateStatusBadgeAndCountdown();
  }

  /**
   * Mục tiêu: Khởi tạo chuỗi dữ liệu (Series) cho biểu đồ LineChart biến động giá theo thời gian.
   * Lý do: Chuẩn bị sẵn Series để thêm điểm giá mới realtime mà không phải vẽ lại toàn bộ trục.
   * Triển khai: Tạo XYChart.Series mới, tắt animation để mượt khi nhận push liên tục và gắn vào priceChart.
   */
  protected void initPriceChart() {
    priceSeries = new XYChart.Series<>();
    priceSeries.setName("Giá đấu (VNĐ)");
    if (priceAxis != null) {
      priceAxis.setForceZeroInRange(false);
    }
    if (timeAxis != null) {
      timeAxis.setAnimated(false);
    }
    if (priceChart != null) {
      priceChart.setAnimated(false);
      priceChart.getData().clear();
      priceChart.getData().add(priceSeries);
    }
  }

  /**
   * Mục tiêu: Thêm một điểm (thời gian, giá) mới lên LineChart an toàn trên JavaFX Application Thread.
   * Lý do: Cập nhật ngay lập tức đường biểu đồ mỗi khi có lượt đặt giá mới từ Server mà không bị chồng điểm cùng giây.
   * Triển khai: Tạo nhãn trục X duy nhất qua buildUniqueChartLabel() và thêm XYChart.Data vào priceSeries trong Platform.runLater().
   */
  protected void appendChartPoint(String timeLabel, BigDecimal price) {
    if (price == null) {
      return;
    }
    String baseTime = (timeLabel != null && !timeLabel.isBlank())
        ? timeLabel.trim()
        : LocalDateTime.now().format(CHART_TIME_FORMAT);
    Platform.runLater(() -> {
      if (priceSeries == null) {
        initPriceChart();
      }
      if (priceSeries != null) {
        int nextIndex = priceSeries.getData().size() + 1;
        String uniqueLabel = buildUniqueChartLabel(baseTime, nextIndex);
        priceSeries.getData().add(new XYChart.Data<>(uniqueLabel, price.doubleValue()));
      }
    });
  }

  /**
   * Mục tiêu: Vẽ lại toàn bộ đường biến động giá trên LineChart từ danh sách lịch sử bid.
   * Lý do: Đồng bộ biểu đồ theo đúng thứ tự thời gian tăng dần khi vừa mở phòng đấu giá hoặc nhận lịch sử mới.
   * Triển khai: Xóa các điểm cũ trên priceSeries rồi nạp lần lượt từng điểm với nhãn trục X duy nhất (#index + HH:mm:ss).
   */
  protected void rebuildChartFromBids(List<Map<String, Object>> bidsAscending) {
    Platform.runLater(() -> {
      if (priceSeries == null) {
        initPriceChart();
      }
      if (priceSeries == null) {
        return;
      }
      priceSeries.getData().clear();
      if (timeAxis != null) {
        timeAxis.getCategories().clear();
      }
      if (bidsAscending == null) {
        return;
      }
      int index = 0;
      for (Map<String, Object> bid : bidsAscending) {
        String timeText = formatTimeLabel(readString(bid, "bidTime", "timestamp", "createdAt", "time"));
        BigDecimal amount = readBigDecimal(bid, "amount", "price");
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
          index++;
          String uniqueLabel = buildUniqueChartLabel(timeText, index);
          priceSeries.getData().add(new XYChart.Data<>(uniqueLabel, amount.doubleValue()));
        }
      }
    });
  }

  /**
   * Mục tiêu: Tạo nhãn trục X duy nhất cho mỗi lượt đặt giá trên CategoryAxis của LineChart.
   * Lý do: Tránh lỗi nhiều lượt bid (đặc biệt Auto-Bid) diễn ra trong cùng 1 giây bị JavaFX xếp chồng thành cột dọc.
   * Triển khai: Ghép số thứ tự lượt bid (#index) với mốc thời gian HH:mm:ss trên 2 dòng gọn gàng.
   */
  public static String buildUniqueChartLabel(String timeLabel, int bidIndex) {
    String safeTime = (timeLabel != null && !timeLabel.isBlank()) ? timeLabel.trim() : "--:--:--";
    int safeIndex = Math.max(1, bidIndex);
    return "#" + safeIndex + "\n" + safeTime;
  }

  /**
   * Mục tiêu: Trích xuất nhãn giờ:phút:giây (HH:mm:ss) từ chuỗi thời gian ISO-8601 hoặc văn bản.
   * Lý do: Hiển thị trục X gọn đẹp đúng như mockup biểu đồ giá và lịch sử bid.
   * Triển khai: Parse LocalDateTime nếu hợp lệ; nếu không, giữ chuỗi gốc hoặc lấy giờ hiện tại.
   */
  public static String formatTimeLabel(String rawTimestamp) {
    if (rawTimestamp == null || rawTimestamp.isBlank()) {
      return LocalDateTime.now().format(CHART_TIME_FORMAT);
    }
    try {
      return LocalDateTime.parse(rawTimestamp.trim()).format(CHART_TIME_FORMAT);
    } catch (Exception ignored) {
      return rawTimestamp.trim();
    }
  }

  /**
   * Mục tiêu: Tải danh sách lịch sử đặt giá (BID_HISTORY) từ Server trên luồng nền.
   * Lý do: Hiển thị đầy đủ các lượt đặt giá trước đó và vẽ lại đường biểu đồ giá khi vào phòng.
   * Triển khai: Gửi BID_HISTORY qua ClientModel.sendAndWait(), parse danh sách và gọi renderBidHistory().
   */
  protected void loadBidHistoryAsync() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.BID_HISTORY.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> bids = parseBidList(res.getData());
          renderBidHistory(bids);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-bid-history-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Đổ danh sách lịch sử đặt giá lên ListView (mới nhất ở trên) và đồng bộ LineChart.
   * Lý do: Người dùng dễ theo dõi lượt đặt giá mới nhất ở đầu danh sách và xu hướng tăng giá trên biểu đồ.
   * Triển khai: Format từng dòng theo mẫu "HH:mm:ss | username | giá VNĐ", đảo ngược cho ListView và giữ tăng dần cho biểu đồ.
   */
  protected void renderBidHistory(List<Map<String, Object>> bidsAscending) {
    rebuildChartFromBids(bidsAscending);

    List<String> linesNewestFirst = new ArrayList<>();
    if (bidsAscending != null) {
      for (int i = bidsAscending.size() - 1; i >= 0; i--) {
        Map<String, Object> bid = bidsAscending.get(i);
        String timeText = formatTimeLabel(readString(bid, "bidTime", "timestamp", "createdAt", "time"));
        String bidder = readString(bid, "bidderUsername", "username", "bidderName", "bidderId");
        BigDecimal amount = readBigDecimal(bid, "amount", "price");
        linesNewestFirst.add(formatBidHistoryEntry(timeText, bidder, amount));
      }
    }

    Platform.runLater(() -> {
      if (bidHistoryListView == null) {
        return;
      }
      ObservableList<String> items = FXCollections.observableArrayList(linesNewestFirst);
      bidHistoryListView.setItems(items);
    });
  }

  /**
   * Mục tiêu: Chèn ngay một dòng lịch sử đặt giá mới vào đầu ListView khi có sự kiện đặt giá realtime.
   * Lý do: Cập nhật danh sách tức thì mà không cần gọi lại BID_HISTORY toàn bộ.
   * Triển khai: Thêm chuỗi đã định dạng vào vị trí 0 của bidHistoryListView trên JavaFX Application Thread.
   */
  protected void prependBidHistoryEntry(String timeLabel, String bidder, BigDecimal amount) {
    String entry = formatBidHistoryEntry(timeLabel, bidder, amount);
    Platform.runLater(() -> {
      if (bidHistoryListView != null) {
        bidHistoryListView.getItems().add(0, entry);
      }
    });
  }

  /**
   * Mục tiêu: Định dạng một dòng lịch sử đặt giá theo chuẩn "HH:mm:ss | username | số_tiền VNĐ".
   * Lý do: Khớp đúng định dạng hiển thị trong thiết kế phòng đấu giá và dễ kiểm thử.
   * Triển khai: Dùng MoneyInputFormatter.formatCommaVnd() nối với thời gian và tên người đặt giá.
   */
  public static String formatBidHistoryEntry(String timeLabel, String bidder, BigDecimal amount) {
    String time = (timeLabel != null && !timeLabel.isBlank()) ? timeLabel.trim() : "--:--:--";
    String user = (bidder != null && !bidder.isBlank()) ? bidder.trim() : "ẩn danh";
    return time + " | " + user + " | " + MoneyInputFormatter.formatCommaVnd(amount);
  }

  /** Chuyển đổi dữ liệu phản hồi JSON từ BID_HISTORY sang danh sách Map chuẩn. */
  private List<Map<String, Object>> parseBidList(Object rawData) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get("bids") instanceof List<?>) {
      listObj = wrapper.get("bids");
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object item : rawList) {
      if (item instanceof Map<?, ?> rawMap) {
        Map<String, Object> converted = new HashMap<>();
        rawMap.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /**
   * Mục tiêu: Tải thông tin chi tiết phiên (GET_AUCTION) và đăng ký theo dõi (WATCH_AUCTION) trên luồng nền.
   * Lý do: Không chặn luồng giao diện JavaFX khi chờ dữ liệu JSON từ Server.
   * Triển khai: Gửi GET_AUCTION qua ClientModel.sendAndWait(), nạp dữ liệu vào state và renderAuctionDetails().
   */
  protected void loadAuctionDetailAsync() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        model.sendRequest(ActionType.WATCH_AUCTION.name(), payload);
        Response res = model.sendAndWait(ActionType.GET_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess() && res.getData() instanceof Map<?, ?> map) {
          applyAuctionMap(map);
          renderAuctionDetails(map);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-auction-detail-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Cập nhật các trường trạng thái phiên đấu giá từ Map dữ liệu JSON. */
  protected void applyAuctionMap(Map<?, ?> map) {
    this.sellerId = readString(map, "sellerId");
    this.sellerUsername = readString(map, "sellerUsername", "sellerName", "sellerId");
    String status = readString(map, "status");
    if (!status.isBlank()) {
      this.currentStatus = status;
    }
    this.startingPrice = readBigDecimal(map, "startingPrice");
    this.currentPrice = readBigDecimal(map, "currentPrice", "startingPrice");
    this.minIncrement = readBigDecimal(map, "minBidStep", "minBidIncrement", "minIncrement", "step");
    this.bidCount = readInt(map, "bidCount", "totalBids");
    this.currentWinner = readString(map, "winnerName", "currentWinnerUsername", "currentWinnerName", "currentWinnerId");
    String endTimeRaw = readString(map, "endTime");
    if (!endTimeRaw.isBlank()) {
      try {
        this.endTime = LocalDateTime.parse(endTimeRaw);
      } catch (Exception ignored) {
        // Giữ nguyên endTime nếu chuỗi thời gian không phải ISO-8601
      }
    }
  }

  /**
   * Mục tiêu: Hiển thị chi tiết sản phẩm, người bán, giá khởi điểm, giá hiện tại, bước nhảy và người dẫn đầu.
   * Lý do: Cập nhật đồng bộ toàn bộ thông tin trên cột trái của phòng đấu giá.
   * Triển khai: Bọc toàn bộ thao tác đổi text và nạp ảnh trong Platform.runLater().
   */
  protected void renderAuctionDetails(Map<?, ?> map) {
    String itemName = readString(map, "itemName", "name", "title");
    String category = readString(map, "category", "itemCategory");
    String description = readString(map, "itemDescription", "description");
    String imageUrl = readString(map, "imageUrl", "imagePath");

    Platform.runLater(() -> {
      if (itemNameLabel != null && !itemName.isBlank()) {
        itemNameLabel.setText(itemName);
      }
      if (categoryLabel != null) {
        categoryLabel.setText(AuctionCardFactory.formatCategoryDisplay(category));
      }
      if (descriptionLabel != null) {
        descriptionLabel.setText(description);
      }
      if (sellerLabel != null) {
        sellerLabel.setText("Người bán: " + (sellerUsername.isBlank() ? "-" : sellerUsername));
      }
      if (startingPriceLabel != null) {
        startingPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(startingPrice));
      }
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(currentPrice));
      }
      if (minIncrementLabel != null) {
        minIncrementLabel.setText(MoneyInputFormatter.formatCommaVnd(minIncrement));
      }
      if (bidCountLabel != null) {
        bidCountLabel.setText(String.valueOf(bidCount));
      }
      if (leaderLabel != null) {
        leaderLabel.setText(currentWinner.isBlank() ? "Chưa có" : currentWinner);
      }
      String resolvedImage = AuctionCardFactory.resolveProductImageUrl(imageUrl, itemName, category);
      if (itemImageView != null && !resolvedImage.isBlank()) {
        try {
          Image img = new Image(resolvedImage, 0, 0, true, true, false);
          if (!img.isError()) {
            itemImageView.setSmooth(true);
            itemImageView.setImage(img);
          }
        } catch (IllegalArgumentException ignored) {
          // Bỏ qua nếu URL ảnh không hợp lệ
        }
      }
      updateStatusBadgeAndCountdown();
    });
  }

  /**
   * Mục tiêu: Khởi chạy bộ đếm ngược mỗi 1 giây trên JavaFX Application Thread.
   * Lý do: Cập nhật thời gian còn lại theo thời gian thực và cảnh báo đỏ trong 30 giây cuối.
   * Triển khai: Dùng Timeline lặp vô hạn với KeyFrame 1 giây gọi updateStatusBadgeAndCountdown().
   */
  protected void startCountdownTimer() {
    stopCountdownTimer();
    countdownTimeline = new Timeline(
        new KeyFrame(javafx.util.Duration.seconds(1), e -> updateStatusBadgeAndCountdown()));
    countdownTimeline.setCycleCount(Timeline.INDEFINITE);
    countdownTimeline.play();
  }

  /** Dừng bộ đếm ngược khi rời khỏi màn hình Phòng đấu giá để tránh rò rỉ tài nguyên. */
  protected void stopCountdownTimer() {
    if (countdownTimeline != null) {
      countdownTimeline.stop();
      countdownTimeline = null;
    }
  }

  /**
   * Mục tiêu: Cập nhật badge trạng thái phiên và đồng hồ đếm ngược trên TopBar.
   * Lý do: Đồng bộ trực quan trạng thái phiên (đang diễn ra / đã kết thúc) và khóa nút đặt giá khi hết phiên.
   * Triển khai: Tính số giây còn lại so với endTime, đổi CSS badge và class countdown-label/countdown-urgent.
   */
  protected void updateStatusBadgeAndCountdown() {
    String statusUpper = currentStatus != null ? currentStatus.trim().toUpperCase(Locale.ROOT) : "RUNNING";
    boolean isEnded = "FINISHED".equals(statusUpper)
        || "PAID".equals(statusUpper)
        || "CANCELED".equals(statusUpper)
        || "CANCELLED".equals(statusUpper);

    long remainingSeconds = -1;
    if (endTime != null) {
      remainingSeconds = Duration.between(LocalDateTime.now(), endTime).getSeconds();
      if (remainingSeconds <= 0) {
        remainingSeconds = 0;
        if ("RUNNING".equals(statusUpper)) {
          isEnded = true;
          statusUpper = "FINISHED";
        }
      }
    }

    final boolean endedFinal = isEnded;
    final String finalStatus = statusUpper;
    final long finalRemaining = remainingSeconds;

    Platform.runLater(() -> {
      if (statusBadgeLabel != null) {
        statusBadgeLabel.getStyleClass().removeAll(
            "badge-running", "badge-pending", "badge-finished", "badge-paid", "badge-cancelled");
        statusBadgeLabel.getStyleClass().add(AuctionCardFactory.resolveStatusBadgeClass(finalStatus));
        statusBadgeLabel.setText(
            "Phiên đấu giá " + AuctionCardFactory.formatStatusDisplay(finalStatus).toLowerCase(Locale.ROOT));
      }

      if (countdownLabel != null) {
        countdownLabel.getStyleClass().removeAll("countdown-label", "countdown-urgent");
        if (endedFinal) {
          countdownLabel.getStyleClass().add("countdown-urgent");
          countdownLabel.setText("Phiên đã kết thúc");
        } else if (finalRemaining >= 0) {
          countdownLabel.getStyleClass().add(finalRemaining <= 30 ? "countdown-urgent" : "countdown-label");
          countdownLabel.setText(formatRemainingSeconds(finalRemaining));
        } else {
          countdownLabel.getStyleClass().add("countdown-label");
          countdownLabel.setText("--:--");
        }
      }

      if (placeBidButton != null) {
        placeBidButton.setDisable(endedFinal);
      }
      if (setAutoBidButton != null) {
        setAutoBidButton.setDisable(endedFinal);
      }
      updateWinnerBanner(finalStatus);
    });
  }

  /**
   * Mục tiêu: Hiển thị hoặc ẩn banner thắng phiên đấu giá kèm số tiền phải trả, phí phạt 40% và đếm ngược thanh toán.
   * Lý do: Đáp ứng đúng luồng hậu đấu giá khi người dùng hiện tại là người thắng phiên FINISHED.
   * Triển khai: Kiểm tra trạng thái FINISHED và người thắng trùng khớp user hiện tại, tính phí phạt và đếm ngược 5 phút.
   */
  protected void updateWinnerBanner(String statusUpper) {
    if (winnerBannerBox == null) {
      return;
    }
    ClientModel model = ClientModel.getInstance();
    boolean isCurrentUserWinner = isCurrentUserWinner(model.getUserId(), model.getUsername(), currentWinner);
    boolean showBanner = "FINISHED".equals(statusUpper) && isCurrentUserWinner && !paymentSettled;

    winnerBannerBox.setVisible(showBanner);
    winnerBannerBox.setManaged(showBanner);

    if (!showBanner) {
      return;
    }

    if (autoPayDeadline == null) {
      autoPayDeadline = LocalDateTime.now().plusSeconds(AUTO_PAY_WINDOW_SECONDS);
    }

    BigDecimal penalty = calculateForfeitPenalty(startingPrice);
    if (winnerPayAmountLabel != null) {
      winnerPayAmountLabel.setText("Số tiền phải trả: " + MoneyInputFormatter.formatCommaVnd(currentPrice));
    }
    if (winnerPenaltyLabel != null) {
      winnerPenaltyLabel.setText(
          "Nếu bỏ, bạn sẽ mất "
              + MoneyInputFormatter.formatCommaVnd(penalty)
              + " phí phạt (40% giá khởi điểm) cho người bán.");
    }

    long secondsLeft = Duration.between(LocalDateTime.now(), autoPayDeadline).getSeconds();
    if (secondsLeft <= 0) {
      if (winnerCountdownLabel != null) {
        winnerCountdownLabel.setText("⏱ Đang tự động thanh toán...");
      }
      handlePayWinner();
    } else if (winnerCountdownLabel != null) {
      winnerCountdownLabel.setText("⏱ Tự động thanh toán sau " + formatRemainingSeconds(secondsLeft));
    }
  }

  /**
   * Mục tiêu: Tính mức phí phạt bằng 40% giá khởi điểm nếu người thắng bỏ nhận hàng.
   * Lý do: Tách hàm tính thuần bằng BigDecimal để tránh sai số dấu phẩy động và dễ viết unit test.
   * Triển khai: Nhân startingPrice với 0.40 và làm tròn HALF_UP về đơn vị VNĐ nguyên.
   */
  public static BigDecimal calculateForfeitPenalty(BigDecimal startingPrice) {
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    return startingPrice.multiply(FORFEIT_PENALTY_RATE).setScale(0, RoundingMode.HALF_UP);
  }

  /** Kiểm tra người dùng hiện tại có trùng khớp với người thắng phiên đấu giá hay không. */
  public static boolean isCurrentUserWinner(String userId, String username, String winner) {
    if (winner == null || winner.isBlank()) {
      return false;
    }
    if (userId != null && !userId.isBlank() && userId.equals(winner)) {
      return true;
    }
    return username != null && !username.isBlank() && username.equalsIgnoreCase(winner);
  }

  /**
   * Mục tiêu: Định dạng số giây còn lại thành chuỗi mm:ss hoặc HH:mm:ss.
   * Lý do: Tách hàm thuần định dạng đồng hồ đếm ngược để dùng chung và dễ viết unit test.
   * Triển khai: Quy đổi giờ, phút, giây và pad 2 chữ số 0.
   */
  public static String formatRemainingSeconds(long totalSeconds) {
    if (totalSeconds <= 0) {
      return "00:00";
    }
    long hours = totalSeconds / 3600;
    long minutes = (totalSeconds % 3600) / 60;
    long seconds = totalSeconds % 60;
    if (hours > 0) {
      return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format("%02d:%02d", minutes, seconds);
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá đặt thủ công, chặn người bán tự đấu giá và gửi PLACE_BID bất đồng bộ.
   * Lý do: Ngăn đặt giá sai quy định ngay ở Client và không làm đơ giao diện khi gửi qua Socket.
   * Triển khai: Validate qua validateManualBid(...), khóa nút Đặt giá tạm thời và gọi ClientModel.sendAndWait().
   */
  @FXML
  public void handlePlaceBid() {
    ClientModel model = ClientModel.getInstance();
    boolean selfBid = isSellerSelfBidding(
        model.getUserId(), model.getUsername(), sellerId, sellerUsername);
    String rawText = bidAmountField != null ? bidAmountField.getText().trim() : "";
    BigDecimal amount = MoneyInputFormatter.parseAmount(rawText);

    String error = validateManualBid(amount, currentPrice, minIncrement, selfBid);
    if (error != null) {
      setLabelMessage(bidMessageLabel, error, true);
      return;
    }

    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(bidMessageLabel, "Chưa kết nối tới máy chủ để đặt giá!", true);
      return;
    }

    setButtonDisabled(placeBidButton, true);
    setLabelMessage(bidMessageLabel, "Đang gửi lệnh đặt giá...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);
        payload.put("amount", amount);

        Response res = model.sendAndWait(ActionType.PLACE_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(bidMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(
              bidMessageLabel,
              "Đặt giá thành công " + MoneyInputFormatter.formatCommaVnd(amount) + "!",
              false);
          Platform.runLater(() -> {
            if (bidAmountField != null) {
              bidAmountField.clear();
            }
          });
          loadAuctionDetailAsync();
          loadBidHistoryAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              bidMessageLabel,
              err != null && !err.isBlank() ? err : "Đặt giá không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(bidMessageLabel, "Thao tác đặt giá bị gián đoạn.", true);
      } finally {
        setButtonDisabled(placeBidButton, false);
      }
    }, "client-place-bid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra người dùng hiện tại có phải chủ phiên đấu giá (người bán) hay không.
   * Lý do: Ngăn người bán tự đặt giá phiên do mình tạo ra theo yêu cầu nghiệp vụ.
   * Triển khai: So khớp userId với sellerId hoặc username với sellerUsername.
   */
  public static boolean isSellerSelfBidding(
      String currentUserId, String currentUsername, String sellerId, String sellerUsername) {
    if (currentUserId != null && !currentUserId.isBlank() && currentUserId.equals(sellerId)) {
      return true;
    }
    return currentUsername != null
        && !currentUsername.isBlank()
        && sellerUsername != null
        && currentUsername.equalsIgnoreCase(sellerUsername);
  }

  /**
   * Mục tiêu: Kiểm tra tính hợp lệ của giá đặt thủ công.
   * Lý do: Tách logic kiểm tra thuần khỏi JavaFX để đảm bảo tính đúng đắn và dễ viết unit test.
   * Triển khai: Chặn tự đặt giá, kiểm tra số dương và đảm bảo giá đặt >= giá hiện tại + bước nhảy tối thiểu.
   */
  public static String validateManualBid(
      BigDecimal amount, BigDecimal currentPrice, BigDecimal minIncrement, boolean isSelfBid) {
    if (isSelfBid) {
      return "Bạn không thể đấu giá phiên của chính mình!";
    }
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      return "Vui lòng nhập số tiền đặt giá hợp lệ (> 0)!";
    }
    BigDecimal base = currentPrice != null ? currentPrice : BigDecimal.ZERO;
    BigDecimal step = (minIncrement != null && minIncrement.compareTo(BigDecimal.ZERO) > 0)
        ? minIncrement
        : BigDecimal.ONE;
    BigDecimal minRequired = base.add(step);
    if (amount.compareTo(minRequired) < 0) {
      return "Giá đặt tối thiểu phải từ " + MoneyInputFormatter.formatCommaVnd(minRequired) + "!";
    }
    return null;
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  protected void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá tối đa, bước nhảy và gửi lệnh SET_AUTO_BID bất đồng bộ lên Server.
   * Lý do: Cho phép người đấu giá cấu hình tự động nâng giá khi bị vượt mà không cần theo dõi liên tục.
   * Triển khai: Validate qua validateAutoBid(...), gửi payload JSON chứa auctionId, maxAmount, step trên luồng nền.
   */
  @FXML
  public void handleSetAutoBid() {
    ClientModel model = ClientModel.getInstance();
    boolean selfBid = isSellerSelfBidding(
        model.getUserId(), model.getUsername(), sellerId, sellerUsername);
    BigDecimal maxAmount = MoneyInputFormatter.parseAmount(
        autoBidMaxField != null ? autoBidMaxField.getText().trim() : "");
    BigDecimal stepAmount = MoneyInputFormatter.parseAmount(
        autoBidStepField != null ? autoBidStepField.getText().trim() : "");

    String error = validateAutoBid(maxAmount, stepAmount, currentPrice, minIncrement, selfBid);
    if (error != null) {
      setLabelMessage(autoBidMessageLabel, error, true);
      return;
    }

    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(autoBidMessageLabel, "Chưa kết nối tới máy chủ để đăng ký Auto-Bid!", true);
      return;
    }

    setButtonDisabled(setAutoBidButton, true);
    setLabelMessage(autoBidMessageLabel, "Đang đăng ký Auto-Bid...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);
        payload.put("maxAmount", maxAmount);
        payload.put("step", stepAmount != null ? stepAmount : minIncrement);

        Response res = model.sendAndWait(ActionType.SET_AUTO_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(autoBidMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(
              autoBidMessageLabel,
              "Đã bật Auto-Bid tối đa " + MoneyInputFormatter.formatCommaVnd(maxAmount) + "!",
              false);
          Platform.runLater(() -> {
            if (cancelAutoBidButton != null) {
              cancelAutoBidButton.setVisible(true);
              cancelAutoBidButton.setManaged(true);
            }
          });
        } else {
          String err = res.getMessage();
          setLabelMessage(
              autoBidMessageLabel,
              err != null && !err.isBlank() ? err : "Đăng ký Auto-Bid không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(autoBidMessageLabel, "Thao tác đăng ký Auto-Bid bị gián đoạn.", true);
      } finally {
        setButtonDisabled(setAutoBidButton, false);
      }
    }, "client-set-autobid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Gửi yêu cầu CANCEL_AUTO_BID bất đồng bộ để tắt chế độ tự động đặt giá.
   * Lý do: Cho phép người dùng chủ động dừng Auto-Bid bất cứ lúc nào trong phiên.
   * Triển khai: Chạy luồng nền gửi CANCEL_AUTO_BID qua ClientModel và ẩn nút Huỷ khi thành công.
   */
  @FXML
  public void handleCancelAutoBid() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      setLabelMessage(autoBidMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(cancelAutoBidButton, true);
    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(ActionType.CANCEL_AUTO_BID.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          setLabelMessage(autoBidMessageLabel, "Đã huỷ Auto-Bid cho phiên này.", false);
          Platform.runLater(() -> {
            if (cancelAutoBidButton != null) {
              cancelAutoBidButton.setVisible(false);
              cancelAutoBidButton.setManaged(false);
            }
          });
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể huỷ Auto-Bid!";
          setLabelMessage(autoBidMessageLabel, err, true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setButtonDisabled(cancelAutoBidButton, false);
      }
    }, "client-cancel-autobid-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ giá tối đa và bước nhảy cho cấu hình Auto-Bid.
   * Lý do: Tách hàm kiểm tra thuần giúp đảm bảo giá tối đa cao hơn giá hiện tại và bước nhảy đủ tối thiểu.
   * Triển khai: Chặn tự đặt giá, kiểm tra maxAmount > currentPrice và step >= minIncrement nếu người dùng có nhập.
   */
  public static String validateAutoBid(
      BigDecimal maxAmount,
      BigDecimal stepAmount,
      BigDecimal currentPrice,
      BigDecimal minIncrement,
      boolean isSelfBid) {
    if (isSelfBid) {
      return "Bạn không thể bật Auto-Bid cho phiên của chính mình!";
    }
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      return "Vui lòng nhập giá tối đa hợp lệ (> 0)!";
    }
    BigDecimal base = currentPrice != null ? currentPrice : BigDecimal.ZERO;
    if (maxAmount.compareTo(base) <= 0) {
      return "Giá tối đa phải lớn hơn giá hiện tại (" + MoneyInputFormatter.formatCommaVnd(base) + ")!";
    }
    if (stepAmount != null) {
      if (stepAmount.compareTo(BigDecimal.ZERO) <= 0) {
        return "Bước nhảy phải lớn hơn 0!";
      }
      if (minIncrement != null
          && minIncrement.compareTo(BigDecimal.ZERO) > 0
          && stepAmount.compareTo(minIncrement) < 0) {
        return "Bước nhảy tối thiểu là " + MoneyInputFormatter.formatCommaVnd(minIncrement) + "!";
      }
    }
    return null;
  }

  /**
   * Mục tiêu: Xác nhận thanh toán toàn bộ số tiền thắng phiên đấu giá.
   * Lý do: Hoàn tất giao dịch sau khi người dùng thắng phiên và cập nhật trạng thái sang PAID.
   * Triển khai: Đánh dấu paymentSettled, khóa nút thanh toán, cập nhật trạng thái PAID và thông báo cho người dùng.
   */
  @FXML
  public void handlePayWinner() {
    if (paymentSettled) {
      return;
    }
    paymentSettled = true;
    currentStatus = "PAID";
    setButtonDisabled(payNowButton, true);
    setButtonDisabled(forfeitButton, true);
    setLabelMessage(
        bidMessageLabel,
        "Đã thanh toán thành công " + MoneyInputFormatter.formatCommaVnd(currentPrice) + "!",
        false);
    updateStatusBadgeAndCountdown();
  }

  /**
   * Mục tiêu: Xử lý người thắng từ bỏ nhận hàng và chấp nhận mất phí phạt 40% giá khởi điểm.
   * Lý do: Đáp ứng nghiệp vụ hủy giao dịch sau khi thắng và hiển thị rõ mức phí phạt bị trừ.
   * Triển khai: Tính phí phạt qua calculateForfeitPenalty(), đổi trạng thái sang CANCELED và ẩn banner thắng phiên.
   */
  @FXML
  public void handleForfeitWinner() {
    if (paymentSettled) {
      return;
    }
    paymentSettled = true;
    currentStatus = "CANCELED";
    BigDecimal penalty = calculateForfeitPenalty(startingPrice);
    setButtonDisabled(payNowButton, true);
    setButtonDisabled(forfeitButton, true);
    setLabelMessage(
        bidMessageLabel,
        "Bạn đã bỏ nhận hàng và chịu phí phạt " + MoneyInputFormatter.formatCommaVnd(penalty) + ".",
        true);
    updateStatusBadgeAndCountdown();
  }

  /**
   * Mục tiêu: Hủy theo dõi phiên hiện tại và điều hướng quay lại màn hình danh sách phiên đấu giá.
   * Lý do: Tránh nhận thông báo push thừa sau khi người dùng đã rời khỏi phòng đấu giá.
   * Triển khai: Gửi UNWATCH_AUCTION qua ClientModel và gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    stopCountdownTimer();
    unregisterRealtimePushHandlers();
    ClientModel model = ClientModel.getInstance();
    if (auctionId != null && !auctionId.isBlank() && model.isConnected()) {
      Map<String, Object> payload = new HashMap<>();
      payload.put("auctionId", auctionId);
      model.sendRequest(ActionType.UNWATCH_AUCTION.name(), payload);
    }
    ClientApp.switchScene("auction_list.fxml");
  }

  /** Hiển thị thông báo lỗi hoặc thành công lên Label an toàn trên JavaFX Application Thread. */
  protected void setLabelMessage(Label target, String message, boolean isError) {
    Platform.runLater(() -> {
      if (target == null) {
        return;
      }
      target.getStyleClass().removeAll("text-error", "text-success");
      target.getStyleClass().add(isError ? "text-error" : "text-success");
      target.setText(message != null ? message : "");
    });
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<?, ?> map, String... keys) {
    if (map == null) {
      return "";
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null && !val.toString().isBlank()) {
        return val.toString().trim();
      }
    }
    return "";
  }

  /** Đọc giá trị BigDecimal từ Map theo danh sách khóa ưu tiên. */
  protected static BigDecimal readBigDecimal(Map<?, ?> map, String... keys) {
    if (map == null) {
      return BigDecimal.ZERO;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null) {
        try {
          return new BigDecimal(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return BigDecimal.ZERO;
  }

  /** Đọc giá trị số nguyên từ Map theo danh sách khóa ưu tiên. */
  protected static int readInt(Map<?, ?> map, String... keys) {
    if (map == null) {
      return 0;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val instanceof Number num) {
        return num.intValue();
      }
      if (val != null) {
        try {
          return (int) Double.parseDouble(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return 0;
  }
}
