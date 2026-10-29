/** Data contracts for a future API adapter. This UI preview does not call a server. */
import type { Job, Person, Post, Thread } from "../types";

export interface AresaRepository {
  getProfile(): Promise<Person>;
  getFeed(): Promise<Post[]>;
  getPeople(query?: string): Promise<Person[]>;
  getJobs(query?: string): Promise<Job[]>;
  getConversations(): Promise<Thread[]>;
  saveJob(id: string, saved: boolean): Promise<void>;
  publishPost(content: string): Promise<Post>;
  sendMessage(threadId: string, text: string): Promise<void>;
}
