import { extraNetworkDemoDetails } from "@/lib/network-demo-people";

export type CandidateDetails = {
  about: string;
  location: string;
  school: string;
  skills: string[];
  experience: {
    role: string;
    company: string;
    period?: string;
    location?: string;
    description?: string;
  }[];
  featured: {
    title: string;
    description: string;
    image: string;
    tag: string;
  }[];
};

// Presentation fixtures for Aresa's fictional demo profiles. These details
// stay outside persisted profile data; no degrees or credentials are inferred.
const demoDetails: Record<string, CandidateDetails> = {
  u1: {
    about:
      "Mình thiết kế những trải nghiệm số rõ ràng và dễ sử dụng. Thích bắt đầu từ câu hỏi của người dùng, thử nghiệm bằng prototype và cùng đội ngũ tìm ra giải pháp vừa đủ cho mỗi vấn đề.",
    location: "TP. Hồ Chí Minh, Việt Nam",
    school: "",
    skills: [
      "Product Design",
      "Figma",
      "User Research",
      "Prototyping",
      "Design System",
    ],
    experience: [
      {
        role: "Product Designer",
        company: "Mono Studio",
        location: "TP. Hồ Chí Minh",
        description:
          "Thiết kế luồng sử dụng, xây dựng prototype và phối hợp cùng đội ngũ phát triển để hoàn thiện trải nghiệm sản phẩm.",
      },
    ],
    featured: [
      {
        title: "Làm gọn hành trình đăng ký",
        description:
          "Ghi chép về cách đặt câu hỏi, sắp xếp thông tin và giảm những bước không cần thiết trong một biểu mẫu.",
        image: "/landing/career-workspace.webp",
        tag: "Góc thiết kế",
      },
      {
        title: "Từ cuộc trò chuyện đến bản thiết kế",
        description:
          "Một góc nhìn về việc lắng nghe phản hồi và chuyển những điều quan sát được thành ý tưởng để thử nghiệm.",
        image: "/landing/career-conversation.webp",
        tag: "Chia sẻ kinh nghiệm",
      },
    ],
  },
  u2: {
    about:
      "Mình quan tâm đến cách xây dựng phần mềm dễ hiểu, dễ bảo trì và có ích trong công việc hằng ngày. Thích trao đổi về kiến trúc ứng dụng, chất lượng code và chia sẻ những điều học được với người mới bắt đầu.",
    location: "Hà Nội, Việt Nam",
    school: "",
    skills: ["TypeScript", "React", "Node.js", "PostgreSQL", "Code Review"],
    experience: [
      {
        role: "Software Engineer",
        company: "Nova Digital",
        location: "Hà Nội",
        description:
          "Phát triển tính năng web, phối hợp xây dựng API và trao đổi cùng đội ngũ về giải pháp kỹ thuật phù hợp với sản phẩm.",
      },
    ],
    featured: [
      {
        title: "Chuẩn bị cho buổi phỏng vấn kỹ thuật",
        description:
          "Hỏi rõ bài toán, giải thích cách suy nghĩ và chọn một ví dụ từ dự án để kể câu chuyện của mình.",
        image: "/landing/career-conversation.webp",
        tag: "Chuyện nghề nghiệp",
      },
      {
        title: "Những ghi chú khi làm sản phẩm web",
        description:
          "Cách chia nhỏ một tính năng và giữ cho mã nguồn dễ đọc khi cùng nhiều người xây dựng sản phẩm.",
        image: "/landing/career-workspace.webp",
        tag: "Góc kỹ thuật",
      },
    ],
  },
  u3: {
    about:
      "Mình phát triển backend và quan tâm đến những hệ thống hoạt động ổn định, dễ theo dõi. Thích làm rõ bài toán cùng đồng đội trước khi thiết kế API, mô hình dữ liệu và cách xử lý các tình huống thực tế.",
    location: "Đà Nẵng, Việt Nam",
    school: "",
    skills: ["Java", "Spring Boot", "PostgreSQL", "REST API", "SQL"],
    experience: [
      {
        role: "Backend Developer",
        company: "Lumi Technology",
        location: "Đà Nẵng",
        description:
          "Xây dựng dịch vụ backend, thiết kế API và phối hợp với frontend để xử lý dữ liệu nhất quán giữa các tính năng.",
      },
    ],
    featured: [
      {
        title: "Thiết kế một API dễ sử dụng",
        description:
          "Ghi chú về cách đặt tên, mô tả lỗi và trao đổi hợp đồng dữ liệu trước khi bắt tay vào triển khai.",
        image: "/landing/career-workspace.webp",
        tag: "Góc kỹ thuật",
      },
      {
        title: "Phối hợp giữa frontend và backend",
        description:
          "Những câu hỏi nên thống nhất từ đầu để hai phía cùng hiểu luồng dữ liệu và các trạng thái của sản phẩm.",
        image: "/landing/career-conversation.webp",
        tag: "Làm việc cùng nhau",
      },
    ],
  },
  u4: {
    about:
      "Mình yêu thích phát triển giao diện web bằng React và biến bản thiết kế thành trải nghiệm mượt mà trên nhiều màn hình. Luôn muốn học thêm về khả năng truy cập, cách tổ chức component và những chi tiết giúp người dùng thao tác dễ hơn.",
    location: "Đà Nẵng, Việt Nam",
    school: "",
    skills: [
      "React",
      "TypeScript",
      "CSS",
      "Responsive Design",
      "Accessibility",
    ],
    experience: [
      {
        role: "Frontend Developer",
        company: "Orbit Labs",
        location: "Đà Nẵng",
        description:
          "Xây dựng giao diện responsive, phát triển component dùng chung và hoàn thiện các trạng thái tương tác của ứng dụng.",
      },
    ],
    featured: [
      {
        title: "Từ Figma đến giao diện React",
        description:
          "Ghi chú thực hành về khoảng cách, bố cục responsive và các trạng thái cần có của một component.",
        image: "/landing/career-workspace.webp",
        tag: "Góc frontend",
      },
      {
        title: "Học từ những lần nhận góp ý",
        description:
          "Cách trao đổi với designer và đồng đội để phát hiện những chi tiết có thể làm trải nghiệm tốt hơn.",
        image: "/landing/career-conversation.webp",
        tag: "Chuyện làm sản phẩm",
      },
    ],
  },
  u5: {
    about:
      "Mình xây dựng giao diện với React và quan tâm đến tính nhất quán của sản phẩm. Thích tổ chức các component có thể tái sử dụng, trao đổi qua code review và cùng đội ngũ giải quyết từng vấn đề một cách rõ ràng.",
    location: "Đà Nẵng, Việt Nam",
    school: "",
    skills: ["React", "TypeScript", "Next.js", "Component Design", "CSS"],
    experience: [
      {
        role: "Frontend Developer",
        company: "Lumi Technology",
        location: "Đà Nẵng",
        description:
          "Phát triển ứng dụng React, tổ chức thư viện component và phối hợp với thiết kế để giữ trải nghiệm nhất quán.",
      },
    ],
    featured: [
      {
        title: "Một component, nhiều ngữ cảnh sử dụng",
        description:
          "Cách suy nghĩ về thuộc tính, trạng thái và cách đặt tên khi thiết kế component dùng chung trong nhóm.",
        image: "/landing/career-workspace.webp",
        tag: "Góc frontend",
      },
      {
        title: "Code review cũng là một cuộc trao đổi",
        description:
          "Đặt câu hỏi và giải thích lựa chọn kỹ thuật để mỗi lần góp ý đều giúp cả nhóm hiểu sản phẩm hơn.",
        image: "/landing/career-conversation.webp",
        tag: "Làm việc cùng nhau",
      },
    ],
  },
  u6: {
    about:
      "Mình kết nối nhu cầu người dùng với định hướng sản phẩm và công việc của đội ngũ. Thích làm rõ vấn đề, sắp xếp ưu tiên và tạo không gian để thiết kế, kỹ thuật cùng đóng góp vào giải pháp.",
    location: "TP. Hồ Chí Minh, Việt Nam",
    school: "",
    skills: [
      "Product Management",
      "Product Discovery",
      "Roadmap",
      "User Research",
      "Stakeholder Communication",
    ],
    experience: [
      {
        role: "Product Manager",
        company: "Mono Studio",
        location: "TP. Hồ Chí Minh",
        description:
          "Làm rõ nhu cầu sản phẩm, sắp xếp ưu tiên và phối hợp với thiết kế, kỹ thuật trong quá trình phát triển tính năng.",
      },
    ],
    featured: [
      {
        title: "Bắt đầu từ một vấn đề rõ ràng",
        description:
          "Những câu hỏi giúp đội ngũ thống nhất nhu cầu người dùng trước khi bàn đến danh sách tính năng.",
        image: "/landing/career-conversation.webp",
        tag: "Góc sản phẩm",
      },
      {
        title: "Một roadmap để cùng thảo luận",
        description:
          "Ghi chú về cách chia sẻ ưu tiên, ghi nhận giả định và cập nhật kế hoạch khi có thêm điều mới để học.",
        image: "/landing/career-workspace.webp",
        tag: "Chia sẻ kinh nghiệm",
      },
    ],
  },
};

export function getCandidateDetails(person: {
  id: string;
  name: string;
  headline: string;
  company: string;
}): CandidateDetails {
  const details = Object.prototype.hasOwnProperty.call(demoDetails, person.id)
    ? demoDetails[person.id]
    : undefined;

  const extra = Object.prototype.hasOwnProperty.call(
    extraNetworkDemoDetails,
    person.id,
  )
    ? extraNetworkDemoDetails[person.id]
    : undefined;
  if (extra) {
    return {
      ...extra,
      school: "",
      experience: [
        {
          role: person.headline,
          company: person.company,
          location: extra.location,
        },
      ],
      featured: [],
    };
  }

  return (
    details ?? {
      about: "",
      location: "",
      school: "",
      skills: [],
      experience: [],
      featured: [],
    }
  );
}
