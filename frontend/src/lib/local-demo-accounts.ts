import type { DemoData } from "@/types";

const joined = "10/11/2026";
const members = [
  {
    id: "demo-candidate-01",
    name: "Nguyễn Hoàng Nam",
    email: "candidate1@aresa.demo",
  },
  {
    id: "demo-candidate-02",
    name: "Trần Ngọc Linh",
    email: "candidate2@aresa.demo",
  },
];
const employers = [
  {
    id: "demo-employer-01",
    name: "Lê Anh Tuấn",
    email: "company1@aresa.demo",
    companyName: "Công ty Demo Hải Đăng",
    slug: "demo-hai-dang",
    tax: "0400000001",
    province: "Đà Nẵng",
    address: "Văn phòng demo 01, Hải Châu, Đà Nẵng",
  },
  {
    id: "demo-employer-02",
    name: "Phạm Thu Hà",
    email: "company2@aresa.demo",
    companyName: "Công ty Demo An Phát",
    slug: "demo-an-phat",
    tax: "0100000002",
    province: "Hà Nội",
    address: "Văn phòng demo 02, Cầu Giấy, Hà Nội",
  },
];

// Add missing fixtures once; never overwrite registered accounts or admin decisions.
export function addLocalDemoAccounts(data: DemoData): boolean {
  let changed = false;
  const exists = (account: { id: string; email: string }) =>
    data.accounts.some(
      (item) =>
        item.id === account.id || item.email.toLowerCase() === account.email,
    );
  for (const account of members) {
    if (exists(account)) continue;
    data.accounts.push({
      ...account,
      role: "Thành viên",
      status: "Đang hoạt động",
      joined,
    });
    changed = true;
  }
  for (const account of employers) {
    if (
      exists(account) ||
      data.company.slug === account.slug ||
      data.companyProfiles?.some((company) => company.slug === account.slug)
    )
      continue;
    data.accounts.push({
      id: account.id,
      name: account.name,
      email: account.email,
      companySlug: account.slug,
      role: "Quản trị doanh nghiệp",
      status: "Đang hoạt động",
      joined,
    });
    data.companyProfiles ??= [];
    data.companyProfiles.push({
      name: account.companyName,
      slug: account.slug,
      industry: "Công nghệ thông tin",
      size: "11–50 nhân viên",
      location: account.address,
      website: "",
      about:
        "Doanh nghiệp mẫu để kiểm thử luồng chờ duyệt xác minh trên Aresa.",
      verified: false,
      following: false,
      chatbot: false,
      botSources: [],
      handoffRule: "",
      admins: [
        {
          id: `${account.id}-owner`,
          name: account.name,
          email: account.email,
          role: "Quản trị viên chính",
          status: "Đang hoạt động",
        },
      ],
    });
    data.requests.push({
      id: `${account.id}-verification`,
      company: account.companyName,
      companySlug: account.slug,
      sender: account.name,
      senderEmail: account.email,
      kind: "Xác minh",
      tax: account.tax,
      date: joined,
      status: "Chờ xét duyệt",
      evidence: `Ho-so-demo-${account.slug}.pdf`,
      businessInfo: {
        legalName: account.companyName,
        taxId: account.tax,
        registeredAddress: account.address,
        province: account.province,
        industry: "Công nghệ thông tin",
        contactEmail: account.email,
        contactPhone: "0900000000",
        companySize: "11–50 nhân viên",
        website: "",
        description:
          "Hồ sơ doanh nghiệp demo phục vụ kiểm thử chức năng xác minh, không phải thông tin pháp lý thực tế.",
      },
    });
    changed = true;
  }
  return changed;
}
