import type { ImageSourcePropType } from "react-native";

export type Role = "member" | "company";
export type VerificationStatus =
  "unsubmitted" | "pending" | "approved" | "rejected";
export type Person = {
  id: string;
  name: string;
  headline: string;
  company: string;
  location: string;
  avatar: ImageSourcePropType;
  mutual: number;
  connected: boolean;
  following: boolean;
  about: string;
  skills: string[];
};
export type Post = {
  id: string;
  authorId?: string;
  author: string;
  company?: boolean;
  headline: string;
  avatar?: ImageSourcePropType;
  time: string;
  content: string;
  image?: ImageSourcePropType;
  likes: number;
  comments: number;
  liked: boolean;
  saved: boolean;
  tag?: string;
  audience?: string;
};
export type Job = {
  id: string;
  title: string;
  company: string;
  location: string;
  salary: string;
  mode: "Hybrid" | "Onsite" | "Remote";
  level: string;
  skills: string[];
  description: string;
  requirements: string[];
  benefits: string[];
  match: number;
  postedLabel: string;
  saved: boolean;
  featured?: boolean;
};
export type Message = { id: string; text: string; own: boolean; time: string };
export type Thread = {
  id: string;
  name: string;
  headline: string;
  avatar: ImageSourcePropType;
  unread: number;
  online: boolean;
  messages: Message[];
};
export type Notice = {
  id: string;
  title: string;
  description: string;
  time: string;
  read: boolean;
  icon: string;
};
export type Company = {
  name: string;
  industry: string;
  location: string;
  about: string;
  verification: VerificationStatus;
  reason: string;
};
