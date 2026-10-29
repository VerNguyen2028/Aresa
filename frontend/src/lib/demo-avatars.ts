import { extraNetworkDemoAvatars } from "@/lib/network-demo-people";

type DemoAvatar = { src: string; kind: "person" | "company" };
const people: Record<string, string> = {
  "Nguyễn Minh Anh": "minh-anh",
  "Đồng Vinh": "minh-anh",
  "Trần Hà Linh": "ha-linh",
  "Nguyễn Đức Huy": "duc-huy",
  "Lê Quốc Bảo": "quoc-bao",
  "Đỗ Thảo Vy": "thao-vy",
  "Phạm Hoàng Nam": "hoang-nam",
  "Vũ Thanh An": "thanh-an",
  "Trần Mai": "tran-mai",
  "Nguyễn Hải": "nguyen-hai",
  ...extraNetworkDemoAvatars,
};
const companies: Record<string, string> = {
  "MB Bank": "mb-bank.png",
  "Lumi Technology": "lumi.svg",
  "Mono Studio": "mono.svg",
  "Nova Digital": "nova.svg",
  "Orbit Labs": "orbit.svg",
};
// Resolve full demo identities, so matching initials cannot show someone else's photo.
export function getDemoAvatar(name: string): DemoAvatar | undefined {
  if (people[name])
    return { src: `/demo/people/${people[name]}.jpg`, kind: "person" };
  if (companies[name])
    return { src: `/demo/companies/${companies[name]}`, kind: "company" };
}
