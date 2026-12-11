export type IssueFocusCandidate = {
  number: number;
  title: string;
  labels: string[];
  updatedAt: string;
  comments?: number;
  reactions?: number;
  isAssigned: boolean;
};

export type IssueFocusResult = IssueFocusCandidate & {
  score: number;
  reasons: string[];
};

const nonNegativeCount = (value: number | undefined): number =>
  typeof value === 'number' && Number.isFinite(value) ? Math.max(0, Math.floor(value)) : 0;

const calculateIssueFocus = (issue: IssueFocusCandidate, now: number): IssueFocusResult => {
  const labels = new Set(issue.labels.map((label) => label.trim().toLowerCase()));
  const reasons: string[] = [];
  let score = 0;

  if (labels.has('priority:critical') || labels.has('critical')) {
    score += 100;
    reasons.push('Critical priority');
  } else if (labels.has('priority:urgent') || labels.has('urgent')) {
    score += 75;
    reasons.push('Urgent priority');
  } else if (labels.has('priority:high') || labels.has('high')) {
    score += 50;
    reasons.push('High priority');
  }

  if (labels.has('bug')) {
    score += 25;
    reasons.push('Bug report');
  }

  const comments = nonNegativeCount(issue.comments);
  const reactions = nonNegativeCount(issue.reactions);
  const engagementScore = Math.min(comments, 15) * 2 + Math.min(reactions, 10);
  if (engagementScore > 0) {
    score += engagementScore;
    reasons.push(`Community engagement +${engagementScore}`);
  }

  const updatedAt = Date.parse(issue.updatedAt);
  if (Number.isFinite(updatedAt)) {
    const ageInDays = Math.max(0, Math.floor((now - updatedAt) / 86_400_000));
    if (ageInDays >= 90) {
      score += 30;
      reasons.push(`Unupdated for ${ageInDays} days`);
    } else if (ageInDays >= 30) {
      score += 15;
      reasons.push(`Unupdated for ${ageInDays} days`);
    }
  }

  if (issue.isAssigned) {
    score -= 10;
    reasons.push('Already assigned');
  }

  if (reasons.length === 0) reasons.push('No notable triage signals');

  return {...issue, score, reasons};
};

export const planIssueFocus = (
  issues: IssueFocusCandidate[],
  now: Date = new Date(),
): IssueFocusResult[] => {
  const timestamp = now.getTime();
  if (!Number.isFinite(timestamp)) {
    throw new RangeError('The reference date must be valid.');
  }

  return issues
    .map((issue) => calculateIssueFocus(issue, timestamp))
    .sort((left, right) => right.score - left.score || left.number - right.number);
};
