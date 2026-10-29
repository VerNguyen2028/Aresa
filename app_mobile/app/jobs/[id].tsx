import { demoJobs } from "../../src/data/demo";
export { JobDetailScreen as default } from "../../src/screens/JobScreens";
export function generateStaticParams() {
  return demoJobs.map((job) => ({ id: job.id }));
}
