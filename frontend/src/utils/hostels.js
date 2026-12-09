export const INSTITUTIONAL_HOSTELS = [
  {
    key: 'SWAMI_VIVEKANAND',
    code: 'H-SVH',
    name: 'Swami Vivekanand Hall',
    category: "Junior Boys' Hostel",
    eligibility: 'First Year Students',
    description:
      'Dedicated residential hall for first-year male students with structured mentoring, study wings, and supervised campus facilities.',
    displayLabel: "Swami Vivekanand Hall — Junior Boys' Hostel"
  },
  {
    key: 'VIKRAM_SARABHAI',
    code: 'H-ARYA',
    name: 'Vikram Sarabhai Hall',
    category: "Senior Boys' Hostel",
    eligibility: 'Senior Boys',
    description:
      'Senior residential block supporting second-, third-, and fourth-year male students with double rooms, evening gym access, and academic amenities.',
    displayLabel: "Vikram Sarabhai Hall — Senior Boys' Hostel"
  },
  {
    key: 'KALPANA_CHAWLA',
    code: 'H-GARG',
    name: 'Kalpana Chawla Hall',
    category: "Girls' Hostel",
    eligibility: "Girls' Hostel",
    description:
      'Secure residential hall for female scholars featuring 24/7 security gate verification, medical support, and dedicated study rooms.',
    displayLabel: "Kalpana Chawla Hall — Girls' Hostel"
  }
];

export function formatHostelLabel(nameOrCode, hostelType) {
  if (!nameOrCode) return '';
  const match = INSTITUTIONAL_HOSTELS.find(
    (h) => h.name === nameOrCode || h.code === nameOrCode
  );
  if (match) return match.displayLabel;
  if (hostelType === 'JUNIOR_BOYS') return `${nameOrCode} — Junior Boys' Hostel`;
  if (hostelType === 'SENIOR_BOYS' || hostelType === 'BOYS') return `${nameOrCode} — Senior Boys' Hostel`;
  if (hostelType === 'GIRLS') return `${nameOrCode} — Girls' Hostel`;
  return nameOrCode;
}
