import { router } from "expo-router";
import { EmptyState, Screen } from "../src/components/ui";
export default function NotFound() {
  return (
    <Screen>
      <EmptyState
        title="Chưa tìm thấy trang này"
        description="Hãy quay lại bảng tin để tiếp tục khám phá Aresa."
        action="Về bảng tin"
        onAction={() => router.replace("/(tabs)")}
      />
    </Screen>
  );
}
