interface MeteryLogoProps {
  size?: number;
  className?: string;
}

export function MeteryLogo({ size = 28, className = '' }: MeteryLogoProps) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 128 128"
      width={size}
      height={size}
      fill="none"
      className={className}
      aria-hidden="true"
    >
      <rect width="128" height="128" rx="28" fill="#000000" stroke="#27272a" strokeWidth="3" />
      <path d="M 28.6 92.4 A 46 46 0 0 1 60 18.2" stroke="#FBBF24" strokeWidth="8.5" strokeLinecap="round" />
      <path d="M 68 18.2 A 46 46 0 0 1 99.4 92.4" stroke="#22D3EE" strokeWidth="8.5" strokeLinecap="round" />
      <circle cx="40" cy="100" r="3.2" fill="#27272A" />
      <circle cx="64" cy="106" r="3.2" fill="#52525B" />
      <circle cx="88" cy="100" r="3.2" fill="#27272A" />
      <path d="M 55 43 L 39 67 H 50 L 46 86 L 62 61 H 51 L 55 43 Z" fill="#FBBF24" />
      <path d="M 79 44 C 79 44 92 61.5 92 71.5 C 92 78.96 86.18 85 79 85 C 71.82 85 66 78.96 66 71.5 C 66 61.5 79 44 79 44 Z" fill="#22D3EE" />
    </svg>
  );
}
