import { demoPeople } from "../../src/data/demo";
export { PersonScreen as default } from "../../src/screens/SocialScreens";
export function generateStaticParams() {
  return demoPeople.map((person) => ({ id: person.id }));
}
