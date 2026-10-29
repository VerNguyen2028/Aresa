import { demoPeople, demoThreads } from "../../src/data/demo";
export { ConversationScreen as default } from "../../src/screens/AccountScreens";
export function generateStaticParams() {
  return [...demoPeople, ...demoThreads].map((item) => ({ id: item.id }));
}
