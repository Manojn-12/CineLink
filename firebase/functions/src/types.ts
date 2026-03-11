export type ReferralDistribution = number[]; // length 10 percentages
export interface AdminSettings {
  serviceFeePercent: number;
  referralPoolPercent: number;
  companySharePercent: number;
  referralExpiryDays: number;
  referralDistribution: ReferralDistribution;
}