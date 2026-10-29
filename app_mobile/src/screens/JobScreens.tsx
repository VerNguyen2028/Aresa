import { useMemo, useState } from "react";
import {
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import { router, useLocalSearchParams } from "expo-router";
import {
  Button,
  Card,
  Chip,
  CompanyLogo,
  EmptyState,
  Header,
  Icon,
  IconButton,
  Input,
  Screen,
  SectionTitle,
} from "../components/ui";
import { useDemo } from "../state/DemoProvider";
import { colors } from "../theme";

type Job = ReturnType<typeof useDemo>["jobs"][number];

const normalize = (value: string) =>
  value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[đĐ]/g, "d")
    .toLowerCase();

const modeLabel = (mode: Job["mode"]) =>
  ({
    Hybrid: "Làm việc kết hợp",
    Onsite: "Tại văn phòng",
    Remote: "Làm từ xa",
  })[mode];

function JobCard({ job }: { job: Job }) {
  const { toggleSaveJob } = useDemo();
  return (
    <Card
      style={styles.jobCard}
      onPress={() =>
        router.push({ pathname: "/jobs/[id]", params: { id: job.id } })
      }
    >
      <View style={styles.cardTop}>
        <CompanyLogo name={job.company} size={46} />
        <View style={styles.companyHeading}>
          <Text style={styles.companyName} numberOfLines={1}>
            {job.company}
          </Text>
          <Text style={styles.posted}>{job.postedLabel}</Text>
        </View>
        <IconButton
          name={job.saved ? "bookmark" : "bookmark-outline"}
          active={job.saved}
          label={`${job.saved ? "Bỏ lưu" : "Lưu"} ${job.title}`}
          onPress={() => toggleSaveJob(job.id)}
        />
      </View>
      <Text style={styles.jobTitle}>{job.title}</Text>
      <View style={styles.salaryRow}>
        <Icon name="cash-outline" size={18} color={colors.primaryDark} />
        <Text style={styles.salary}>{job.salary}</Text>
        {job.salary !== "Thỏa thuận" && (
          <Text style={styles.salaryUnit}>/ tháng</Text>
        )}
      </View>
      <View style={styles.facts}>
        <View style={styles.fact}>
          <Icon name="location-outline" size={15} color={colors.muted} />
          <Text style={styles.factText}>{job.location}</Text>
        </View>
        <Text style={styles.factDot}>·</Text>
        <Text style={styles.factText}>
          {job.mode === "Hybrid" ? "Hybrid" : modeLabel(job.mode)}
        </Text>
      </View>
      <View style={styles.skills}>
        {job.skills.slice(0, 3).map((skill) => (
          <Chip key={skill} label={skill} small />
        ))}
      </View>
      <View style={styles.cardBottom}>
        <View style={styles.match}>
          <Icon name="sparkles-outline" size={14} color={colors.success} />
          <Text style={styles.matchText}>{job.match}% phù hợp</Text>
        </View>
        <Pressable
          style={styles.viewJob}
          accessibilityRole="button"
          accessibilityLabel={`Xem công việc ${job.title}`}
          onPress={(event) => {
            event.stopPropagation();
            router.push({ pathname: "/jobs/[id]", params: { id: job.id } });
          }}
        >
          <Text style={styles.viewJobText}>Xem công việc</Text>
          <Icon name="arrow-forward" size={16} color={colors.primary} />
        </Pressable>
      </View>
    </Card>
  );
}

export function JobsScreen() {
  const { jobs } = useDemo();
  const [query, setQuery] = useState("");
  const [city, setCity] = useState("Tất cả");
  const [category, setCategory] = useState("Tất cả");
  const [savedOnly, setSavedOnly] = useState(false);
  const [mode, setMode] = useState("Tất cả");
  const [level, setLevel] = useState("Tất cả");
  const [draftMode, setDraftMode] = useState("Tất cả");
  const [draftLevel, setDraftLevel] = useState("Tất cả");
  const [filterOpen, setFilterOpen] = useState(false);
  const cities = ["Tất cả", ...new Set(jobs.map((job) => job.location))];
  const levels = ["Tất cả", ...new Set(jobs.map((job) => job.level))];
  const activeFilters = Number(mode !== "Tất cả") + Number(level !== "Tất cả");
  const filtered = useMemo(
    () =>
      jobs.filter((job) => {
        const isDesign = /design|thiết kế|figma/i.test(
          `${job.title} ${job.skills.join(" ")}`,
        );
        return (
          (!savedOnly || job.saved) &&
          (city === "Tất cả" || job.location === city) &&
          (category === "Tất cả" ||
            (category === "Thiết kế" ? isDesign : !isDesign)) &&
          (mode === "Tất cả" || job.mode === mode) &&
          (level === "Tất cả" || job.level === level) &&
          normalize(
            `${job.title} ${job.company} ${job.skills.join(" ")}`,
          ).includes(normalize(query.trim()))
        );
      }),
    [jobs, query, city, category, mode, level, savedOnly],
  );
  const resetFilters = () => {
    setQuery("");
    setCity("Tất cả");
    setCategory("Tất cả");
    setMode("Tất cả");
    setLevel("Tất cả");
    setSavedOnly(false);
  };
  return (
    <Screen scroll={false}>
      <Header
        title="Việc làm"
        subtitle="Tìm nơi bạn muốn thuộc về"
        right={
          <IconButton
            name={savedOnly ? "bookmark" : "bookmark-outline"}
            active={savedOnly}
            label={savedOnly ? "Hiện tất cả việc làm" : "Xem việc làm đã lưu"}
            onPress={() => setSavedOnly(!savedOnly)}
          />
        }
      />
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.page}
        keyboardShouldPersistTaps="handled"
      >
        <View style={styles.searchRow}>
          <View style={styles.grow}>
            <Input
              icon="search-outline"
              placeholder="Vị trí, kỹ năng hoặc công ty"
              value={query}
              onChangeText={setQuery}
              accessibilityLabel="Tìm công việc"
              returnKeyType="search"
            />
          </View>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Bộ lọc công việc"
            onPress={() => {
              setDraftMode(mode);
              setDraftLevel(level);
              setFilterOpen(true);
            }}
            style={[
              styles.filterButton,
              activeFilters > 0 && styles.filterActive,
            ]}
          >
            <Icon
              name="options-outline"
              size={22}
              color={activeFilters ? colors.primary : colors.ink}
            />
            {activeFilters > 0 && (
              <View style={styles.filterCount}>
                <Text style={styles.filterCountText}>{activeFilters}</Text>
              </View>
            )}
          </Pressable>
        </View>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.cityFilters}
        >
          {cities.map((value) => (
            <Chip
              key={value}
              label={value === "Tất cả" ? "Mọi địa điểm" : value}
              selected={city === value}
              onPress={() => setCity(value)}
            />
          ))}
        </ScrollView>
        {!query && !savedOnly && city === "Tất cả" && activeFilters === 0 && (
          <View style={styles.opportunityBanner}>
            <View style={styles.opportunityCopy}>
              <View style={styles.eyebrowRow}>
                <View style={styles.redDash} />
                <Text style={styles.eyebrow}>CƠ HỘI DÀNH CHO BẠN</Text>
              </View>
              <Text style={styles.bannerTitle}>
                Một bước mới.{"\n"}Nhiều khả năng hơn.
              </Text>
              <Text style={styles.bannerDescription}>
                Khám phá đội ngũ phù hợp với điều bạn đang tìm kiếm.
              </Text>
            </View>
            <View style={styles.briefcaseArt}>
              <View style={styles.artRing} />
              <View style={styles.artIcon}>
                <Icon
                  name="briefcase-outline"
                  size={42}
                  color={colors.primaryDark}
                />
              </View>
              <View style={styles.artSpark}>
                <Icon name="sparkles" size={15} color={colors.primary} />
              </View>
            </View>
          </View>
        )}
        <View style={styles.categoryRow}>
          {["Tất cả", "Công nghệ", "Thiết kế"].map((value) => (
            <Pressable
              key={value}
              accessibilityRole="button"
              accessibilityState={{ selected: category === value }}
              onPress={() => setCategory(value)}
              style={[
                styles.category,
                category === value && styles.categoryActive,
              ]}
            >
              <Text
                style={[
                  styles.categoryText,
                  category === value && styles.categorySelected,
                ]}
              >
                {value}
              </Text>
            </Pressable>
          ))}
        </View>
        <View style={styles.resultsHeading}>
          <Text style={styles.resultTitle}>
            {savedOnly ? "Việc làm đã lưu" : "Gợi ý dành cho bạn"}
          </Text>
          <Text style={styles.resultCount}>{filtered.length} việc làm</Text>
        </View>
        {filtered.length ? (
          filtered.map((job) => <JobCard key={job.id} job={job} />)
        ) : (
          <Card>
            <EmptyState
              icon="search-outline"
              title="Chưa tìm thấy công việc"
              description="Thử một từ khóa khác hoặc mở rộng bộ lọc của bạn."
              action="Xóa bộ lọc"
              onAction={resetFilters}
            />
          </Card>
        )}
        <View style={styles.endNote}>
          <Icon
            name="shield-checkmark-outline"
            size={16}
            color={colors.muted}
          />
          <Text style={styles.endNoteText}>
            Thông tin tuyển dụng trong phiên bản xem trước.
          </Text>
        </View>
      </ScrollView>
      <Modal
        visible={filterOpen}
        transparent
        animationType="slide"
        onRequestClose={() => setFilterOpen(false)}
      >
        <View style={styles.modalBackdrop}>
          <Pressable
            style={StyleSheet.absoluteFill}
            onPress={() => setFilterOpen(false)}
            accessibilityRole="button"
            accessibilityLabel="Đóng bộ lọc"
          />
          <View style={styles.sheet}>
            <View style={styles.sheetHandle} />
            <View style={styles.sheetHeading}>
              <Text style={styles.sheetTitle}>Tìm đúng công việc</Text>
              <IconButton
                name="close"
                label="Đóng bộ lọc"
                onPress={() => setFilterOpen(false)}
              />
            </View>
            <Text style={styles.filterLabel}>Hình thức làm việc</Text>
            <View style={styles.filterOptions}>
              {["Tất cả", "Hybrid", "Onsite", "Remote"].map((value) => (
                <Chip
                  key={value}
                  label={
                    value === "Tất cả"
                      ? "Tất cả"
                      : modeLabel(value as Job["mode"])
                  }
                  selected={draftMode === value}
                  onPress={() => setDraftMode(value)}
                />
              ))}
            </View>
            <Text style={styles.filterLabel}>Cấp bậc</Text>
            <View style={styles.filterOptions}>
              {levels.map((value) => (
                <Chip
                  key={value}
                  label={value}
                  selected={draftLevel === value}
                  onPress={() => setDraftLevel(value)}
                />
              ))}
            </View>
            <View style={styles.sheetActions}>
              <View style={styles.resetAction}>
                <Button
                  label="Đặt lại"
                  variant="outline"
                  onPress={() => {
                    setDraftMode("Tất cả");
                    setDraftLevel("Tất cả");
                  }}
                />
              </View>
              <View style={styles.grow}>
                <Button
                  label="Áp dụng bộ lọc"
                  onPress={() => {
                    setMode(draftMode);
                    setLevel(draftLevel);
                    setFilterOpen(false);
                  }}
                />
              </View>
            </View>
          </View>
        </View>
      </Modal>
    </Screen>
  );
}

function BulletSection({ title, items }: { title: string; items: string[] }) {
  return (
    <View style={styles.detailSection}>
      <Text style={styles.detailSectionTitle}>{title}</Text>
      <View style={styles.bullets}>
        {items.map((item, index) => (
          <View key={`${index}-${item}`} style={styles.bulletRow}>
            <View style={styles.bulletDot} />
            <Text style={styles.bodyText}>{item}</Text>
          </View>
        ))}
      </View>
    </View>
  );
}

export function JobDetailScreen() {
  const params = useLocalSearchParams<{ id: string }>();
  const { jobs, toggleSaveJob, applyJob, appliedJobs } = useDemo();
  const job = jobs.find((item) => item.id === params.id);
  const [confirmOpen, setConfirmOpen] = useState(false);
  if (!job)
    return (
      <Screen>
        <Header title="Chi tiết công việc" back />
        <EmptyState
          icon="briefcase-outline"
          title="Không tìm thấy công việc"
          description="Quay lại danh sách để khám phá các cơ hội khác."
          action="Khám phá việc làm"
          onAction={() => router.replace("/(tabs)/jobs")}
        />
      </Screen>
    );
  const applied = appliedJobs.includes(job.id);
  return (
    <Screen scroll={false}>
      <Header
        title="Chi tiết công việc"
        back
        right={
          <IconButton
            name={job.saved ? "bookmark" : "bookmark-outline"}
            active={job.saved}
            label={job.saved ? "Bỏ lưu việc làm" : "Lưu việc làm"}
            onPress={() => toggleSaveJob(job.id)}
          />
        }
      />
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.detailPage}
      >
        <View style={styles.detailHero}>
          <View style={styles.detailCompanyTop}>
            <CompanyLogo name={job.company} size={62} />
            <View style={styles.grow}>
              <Text style={styles.detailCompany}>{job.company}</Text>
              <View style={styles.fact}>
                <Icon name="location-outline" size={15} color={colors.muted} />
                <Text style={styles.factText}>{job.location}</Text>
              </View>
            </View>
            <View style={styles.detailDemoBadge}>
              <Text style={styles.detailDemoText}>Tin mẫu</Text>
            </View>
          </View>
          <Text style={styles.detailTitle}>{job.title}</Text>
          <View style={styles.detailSalary}>
            <Icon name="cash-outline" size={23} color={colors.primary} />
            <Text style={styles.detailSalaryText}>
              {job.salary}
              {job.salary !== "Thỏa thuận" && (
                <Text style={styles.detailSalaryUnit}> / tháng</Text>
              )}
            </Text>
          </View>
          <View style={styles.detailFacts}>
            <View style={styles.detailFact}>
              <Icon name="briefcase-outline" size={18} color={colors.muted} />
              <Text style={styles.detailFactLabel}>Hình thức</Text>
              <Text style={styles.detailFactValue}>{modeLabel(job.mode)}</Text>
            </View>
            <View style={styles.detailFact}>
              <Icon name="layers-outline" size={18} color={colors.muted} />
              <Text style={styles.detailFactLabel}>Cấp bậc</Text>
              <Text style={styles.detailFactValue}>{job.level}</Text>
            </View>
          </View>
          <View style={styles.skills}>
            {job.skills.map((skill) => (
              <Chip key={skill} label={skill} small />
            ))}
          </View>
          <View style={styles.detailPosted}>
            <Icon name="time-outline" size={15} color={colors.muted} />
            <Text style={styles.posted}>{job.postedLabel}</Text>
          </View>
        </View>
        <View style={styles.detailContent}>
          <View style={styles.detailMatch}>
            <View style={styles.detailMatchIcon}>
              <Icon name="sparkles-outline" size={22} color={colors.success} />
            </View>
            <View style={styles.grow}>
              <Text style={styles.detailMatchTitle}>
                {job.match}% phù hợp với hồ sơ
              </Text>
              <Text style={styles.detailMatchDescription}>
                Gợi ý minh họa dựa trên kỹ năng trong hồ sơ mẫu.
              </Text>
            </View>
          </View>
          <View style={styles.detailSection}>
            <Text style={styles.detailSectionTitle}>Công việc của bạn</Text>
            <Text style={styles.bodyText}>{job.description}</Text>
          </View>
          <BulletSection
            title="Điều chúng mình tìm kiếm"
            items={job.requirements}
          />
          <BulletSection
            title="Những điều bạn nhận được"
            items={job.benefits}
          />
          <View style={styles.companyAbout}>
            <CompanyLogo name={job.company} size={43} />
            <View style={styles.grow}>
              <Text style={styles.companyName}>{job.company}</Text>
              <Text style={styles.companyAboutText}>
                Cùng xây dựng những sản phẩm có ý nghĩa.
              </Text>
            </View>
            <Icon name="business-outline" size={22} color={colors.muted} />
          </View>
        </View>
      </ScrollView>
      <View style={styles.detailFooter}>
        <View style={styles.grow}>
          <Button
            label={applied ? "Xem bản ứng tuyển" : "Ứng tuyển ngay"}
            icon={applied ? "document-text-outline" : "arrow-forward"}
            onPress={() => setConfirmOpen(true)}
          />
        </View>
        <IconButton
          name={job.saved ? "bookmark" : "bookmark-outline"}
          active={job.saved}
          label={job.saved ? "Bỏ lưu việc làm" : "Lưu việc làm"}
          onPress={() => toggleSaveJob(job.id)}
          style={styles.footerSave}
        />
      </View>
      <Modal
        visible={confirmOpen}
        transparent
        animationType="slide"
        onRequestClose={() => setConfirmOpen(false)}
      >
        <View style={styles.modalBackdrop}>
          <Pressable
            style={StyleSheet.absoluteFill}
            onPress={() => setConfirmOpen(false)}
            accessibilityRole="button"
            accessibilityLabel="Đóng bản xem trước ứng tuyển"
          />
          <View style={styles.sheet}>
            <View style={styles.sheetHandle} />
            <View style={styles.sheetHeading}>
              <Text style={styles.sheetTitle}>Xem trước ứng tuyển</Text>
              <IconButton
                name="close"
                label="Đóng bản xem trước ứng tuyển"
                onPress={() => setConfirmOpen(false)}
              />
            </View>
            <View style={styles.applicationCompany}>
              <CompanyLogo name={job.company} size={44} />
              <View style={styles.grow}>
                <Text style={styles.applicationJob}>{job.title}</Text>
                <Text style={styles.posted}>{job.company}</Text>
              </View>
            </View>
            <View style={styles.cvPreview}>
              <View style={styles.cvIcon}>
                <Icon
                  name="document-text-outline"
                  size={24}
                  color={colors.primary}
                />
              </View>
              <View style={styles.grow}>
                <Text style={styles.cvTitle}>Hồ sơ cá nhân của bạn</Text>
                <Text style={styles.cvDescription}>
                  CV và thông tin ứng tuyển sẽ được bổ sung sau.
                </Text>
              </View>
            </View>
            <View style={styles.previewNotice}>
              <Icon
                name="information-circle-outline"
                size={20}
                color={colors.primaryDark}
              />
              <Text style={styles.previewNoticeText}>
                Đây là bản xem thử giao diện. Hồ sơ chưa được gửi đến nhà tuyển
                dụng.
              </Text>
            </View>
            <Button
              label={applied ? "Đã hiểu" : "Lưu bản xem thử"}
              onPress={() => {
                if (!applied) applyJob(job.id);
                setConfirmOpen(false);
              }}
            />
          </View>
        </View>
      </Modal>
    </Screen>
  );
}

export function ApplicationsScreen() {
  const { jobs, appliedJobs } = useDemo();
  const [tab, setTab] = useState("Đã lưu");
  const list = jobs.filter((job) =>
    tab === "Đã lưu" ? job.saved : appliedJobs.includes(job.id),
  );
  return (
    <Screen scroll={false}>
      <Header
        title="Công việc của tôi"
        back
        subtitle="Giữ lại những cơ hội bạn quan tâm"
      />
      <ScrollView
        contentContainerStyle={styles.page}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.applicationTabs}>
          {["Đã lưu", "Bản ứng tuyển"].map((value) => (
            <Chip
              key={value}
              label={value}
              selected={tab === value}
              onPress={() => setTab(value)}
            />
          ))}
        </View>
        <SectionTitle
          title={tab === "Đã lưu" ? "Việc làm đã lưu" : "Bản xem thử ứng tuyển"}
        />
        {tab === "Bản ứng tuyển" && (
          <Text style={styles.applicationHint}>
            Các bản xem thử được giữ trong phiên này, chưa gửi đến nhà tuyển
            dụng.
          </Text>
        )}
        {list.length ? (
          list.map((job) => <JobCard key={job.id} job={job} />)
        ) : (
          <Card>
            <EmptyState
              icon={
                tab === "Đã lưu" ? "bookmark-outline" : "document-text-outline"
              }
              title={
                tab === "Đã lưu"
                  ? "Giữ lại cơ hội yêu thích"
                  : "Chưa có bản ứng tuyển"
              }
              description={
                tab === "Đã lưu"
                  ? "Chạm vào biểu tượng lưu trên công việc bạn quan tâm để xem lại tại đây."
                  : "Khám phá công việc và xem trước hồ sơ ứng tuyển của bạn."
              }
              action="Khám phá việc làm"
              onAction={() => router.push("/(tabs)/jobs")}
            />
          </Card>
        )}
      </ScrollView>
    </Screen>
  );
}

const styles = StyleSheet.create({
  grow: { flex: 1, minWidth: 0 },
  page: { padding: 20, paddingTop: 8, gap: 16, paddingBottom: 28 },
  searchRow: { flexDirection: "row", alignItems: "center", gap: 10 },
  filterButton: {
    width: 49,
    height: 49,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 12,
  },
  filterActive: { borderColor: colors.primary, backgroundColor: colors.soft },
  filterCount: {
    position: "absolute",
    right: -4,
    top: -5,
    backgroundColor: colors.primary,
    width: 18,
    height: 18,
    borderRadius: 9,
    alignItems: "center",
    justifyContent: "center",
  },
  filterCountText: { color: "#fff", fontWeight: "700", fontSize: 10 },
  cityFilters: { flexDirection: "row", gap: 8, paddingBottom: 1 },
  opportunityBanner: {
    backgroundColor: colors.soft,
    borderRadius: 16,
    padding: 20,
    flexDirection: "row",
    overflow: "hidden",
    minHeight: 173,
  },
  opportunityCopy: { flex: 1, zIndex: 1 },
  eyebrowRow: { flexDirection: "row", alignItems: "center", gap: 6 },
  redDash: {
    width: 14,
    height: 3,
    backgroundColor: colors.primary,
    borderRadius: 2,
  },
  eyebrow: {
    color: colors.primaryDark,
    fontSize: 9,
    fontWeight: "700",
    letterSpacing: 1,
  },
  bannerTitle: {
    fontSize: 23,
    fontWeight: "700",
    color: colors.ink,
    lineHeight: 30,
    marginTop: 12,
    letterSpacing: -0.6,
  },
  bannerDescription: {
    color: colors.muted,
    fontSize: 12,
    lineHeight: 19,
    maxWidth: 200,
    marginTop: 8,
  },
  briefcaseArt: {
    width: 78,
    alignSelf: "center",
    height: 100,
    alignItems: "center",
    justifyContent: "center",
    marginLeft: -12,
  },
  artRing: {
    position: "absolute",
    width: 108,
    height: 108,
    borderRadius: 54,
    borderWidth: 1,
    borderColor: "#f5c8d0",
    right: -40,
  },
  artIcon: {
    width: 76,
    height: 76,
    borderRadius: 20,
    backgroundColor: "#fff",
    alignItems: "center",
    justifyContent: "center",
    transform: [{ rotate: "-10deg" }],
    borderWidth: 1,
    borderColor: "#f7d5db",
  },
  artSpark: {
    width: 29,
    height: 29,
    borderRadius: 15,
    backgroundColor: "#fff",
    position: "absolute",
    right: -7,
    top: 1,
    alignItems: "center",
    justifyContent: "center",
  },
  categoryRow: {
    flexDirection: "row",
    gap: 23,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  category: {
    paddingTop: 3,
    paddingBottom: 13,
    borderBottomWidth: 2,
    borderBottomColor: "transparent",
  },
  categoryActive: { borderBottomColor: colors.primary },
  categoryText: { fontSize: 14, fontWeight: "600", color: colors.muted },
  categorySelected: { color: colors.primary },
  resultsHeading: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 8,
    marginTop: 3,
  },
  resultTitle: {
    fontSize: 18,
    fontWeight: "700",
    color: colors.ink,
    letterSpacing: -0.3,
  },
  resultCount: { fontSize: 12, color: colors.muted },
  jobCard: { padding: 17, gap: 12 },
  cardTop: { flexDirection: "row", alignItems: "center", gap: 11 },
  companyHeading: { flex: 1, minWidth: 0, gap: 4 },
  companyName: { fontSize: 14, fontWeight: "600", color: colors.ink },
  posted: { fontSize: 12, color: colors.muted, lineHeight: 17 },
  jobTitle: {
    color: colors.ink,
    fontSize: 18,
    lineHeight: 25,
    fontWeight: "700",
    letterSpacing: -0.35,
  },
  salaryRow: { flexDirection: "row", alignItems: "center", gap: 6 },
  salary: { color: colors.primaryDark, fontSize: 16, fontWeight: "700" },
  salaryUnit: { color: colors.muted, fontSize: 12 },
  facts: {
    flexDirection: "row",
    alignItems: "center",
    flexWrap: "wrap",
    columnGap: 7,
    rowGap: 5,
  },
  fact: { flexDirection: "row", alignItems: "center", gap: 4 },
  factText: { fontSize: 12, color: colors.muted, lineHeight: 18 },
  factDot: { fontSize: 15, color: "#b8bcc5" },
  skills: { flexDirection: "row", flexWrap: "wrap", gap: 6 },
  cardBottom: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 8,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingTop: 12,
    marginTop: 1,
  },
  match: { flexDirection: "row", alignItems: "center", gap: 4 },
  matchText: { color: colors.success, fontSize: 11, fontWeight: "600" },
  viewJob: { flexDirection: "row", alignItems: "center", gap: 5 },
  viewJobText: { color: colors.primary, fontSize: 12, fontWeight: "600" },
  endNote: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "center",
    gap: 6,
    paddingVertical: 5,
  },
  endNoteText: { fontSize: 10, color: colors.muted, flexShrink: 1 },
  modalBackdrop: {
    flex: 1,
    backgroundColor: "rgba(15,19,30,0.42)",
    justifyContent: "flex-end",
  },
  sheet: {
    width: "100%",
    maxWidth: 600,
    alignSelf: "center",
    backgroundColor: colors.surface,
    padding: 22,
    paddingTop: 10,
    paddingBottom: 32,
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    gap: 18,
  },
  sheetHandle: {
    alignSelf: "center",
    width: 36,
    height: 4,
    backgroundColor: "#d9dce2",
    borderRadius: 2,
  },
  sheetHeading: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    gap: 8,
  },
  sheetTitle: { fontSize: 20, fontWeight: "700", color: colors.ink, flex: 1 },
  filterLabel: {
    fontSize: 15,
    color: colors.ink,
    fontWeight: "600",
    marginTop: 4,
  },
  filterOptions: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  sheetActions: { flexDirection: "row", gap: 10, marginTop: 9 },
  resetAction: { width: 108 },
  detailPage: { paddingBottom: 24 },
  detailHero: {
    backgroundColor: colors.surface,
    padding: 22,
    paddingTop: 13,
    gap: 19,
  },
  detailCompanyTop: { flexDirection: "row", alignItems: "center", gap: 12 },
  detailCompany: {
    fontSize: 15,
    fontWeight: "600",
    color: colors.ink,
    marginBottom: 5,
  },
  detailDemoBadge: {
    backgroundColor: colors.background,
    borderRadius: 5,
    paddingHorizontal: 7,
    paddingVertical: 4,
  },
  detailDemoText: { fontSize: 9, fontWeight: "600", color: colors.muted },
  detailTitle: {
    fontSize: 27,
    fontWeight: "700",
    lineHeight: 35,
    letterSpacing: -0.8,
    color: colors.ink,
  },
  detailSalary: { flexDirection: "row", alignItems: "center", gap: 9 },
  detailSalaryText: { fontSize: 21, fontWeight: "700", color: colors.primary },
  detailSalaryUnit: { fontSize: 13, color: colors.muted, fontWeight: "400" },
  detailFacts: {
    flexDirection: "row",
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 11,
    paddingVertical: 14,
  },
  detailFact: { flex: 1, paddingHorizontal: 15, gap: 5 },
  detailFactLabel: { fontSize: 11, color: colors.muted, marginTop: 3 },
  detailFactValue: {
    fontSize: 12,
    color: colors.ink,
    fontWeight: "600",
    lineHeight: 18,
  },
  detailPosted: { flexDirection: "row", alignItems: "center", gap: 5 },
  detailContent: { padding: 20, gap: 24 },
  detailMatch: {
    backgroundColor: "#edf7f2",
    padding: 15,
    borderRadius: 12,
    flexDirection: "row",
    alignItems: "center",
    gap: 11,
  },
  detailMatchIcon: {
    width: 42,
    height: 42,
    backgroundColor: "#fff",
    borderRadius: 12,
    alignItems: "center",
    justifyContent: "center",
  },
  detailMatchTitle: {
    color: "#176347",
    fontSize: 14,
    fontWeight: "700",
    marginBottom: 4,
  },
  detailMatchDescription: { color: "#4f7262", fontSize: 11, lineHeight: 17 },
  detailSection: { gap: 12 },
  detailSectionTitle: {
    fontSize: 18,
    fontWeight: "700",
    color: colors.ink,
    letterSpacing: -0.3,
  },
  bodyText: { fontSize: 14, lineHeight: 23, color: "#4b5360", flex: 1 },
  bullets: { gap: 9 },
  bulletRow: { flexDirection: "row", alignItems: "flex-start", gap: 10 },
  bulletDot: {
    width: 5,
    height: 5,
    borderRadius: 3,
    marginTop: 9,
    backgroundColor: colors.primary,
  },
  companyAbout: {
    backgroundColor: colors.surface,
    padding: 16,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: colors.border,
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
  },
  companyAboutText: {
    fontSize: 11,
    lineHeight: 17,
    color: colors.muted,
    marginTop: 4,
  },
  detailFooter: {
    flexDirection: "row",
    gap: 10,
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingHorizontal: 20,
    paddingVertical: 13,
  },
  footerSave: {
    width: 49,
    height: 49,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 11,
  },
  applicationCompany: { flexDirection: "row", alignItems: "center", gap: 12 },
  applicationJob: {
    fontSize: 17,
    fontWeight: "700",
    lineHeight: 24,
    color: colors.ink,
    marginBottom: 3,
  },
  cvPreview: {
    backgroundColor: colors.background,
    borderRadius: 12,
    padding: 15,
    flexDirection: "row",
    gap: 12,
    alignItems: "center",
  },
  cvIcon: {
    height: 43,
    width: 43,
    borderRadius: 10,
    backgroundColor: "#fff",
    alignItems: "center",
    justifyContent: "center",
  },
  cvTitle: {
    fontSize: 14,
    fontWeight: "600",
    color: colors.ink,
    marginBottom: 4,
  },
  cvDescription: { fontSize: 12, lineHeight: 18, color: colors.muted },
  previewNotice: {
    flexDirection: "row",
    gap: 9,
    backgroundColor: colors.soft,
    borderRadius: 10,
    padding: 14,
  },
  previewNoticeText: {
    fontSize: 12,
    lineHeight: 19,
    color: colors.primaryDark,
    flex: 1,
  },
  applicationTabs: { flexDirection: "row", gap: 9, marginBottom: 6 },
  applicationHint: {
    fontSize: 12,
    lineHeight: 19,
    color: colors.muted,
    marginTop: -6,
  },
});
