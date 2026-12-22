import { initialJobs } from "../data/constants.js";

export function toUiApplication(item) {
  const style = initialJobs.find(
    (job) => job.company.toLowerCase() === item.company.toLowerCase(),
  ) || { color: "#eeeafd", ink: "#6558d8" };
  return {
    ...item,
    type: item.jobType,
    logo: item.company?.slice(0, 1).toUpperCase() || "?",
    color: style.color,
    ink: style.ink,
    match: item.matchScore,
    date: item.createdAt
      ? new Date(item.createdAt).toLocaleDateString(undefined, {
          month: "short",
          day: "numeric",
        })
      : "Just now",
  };
}
