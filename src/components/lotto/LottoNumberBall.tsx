import React from 'react';

interface LottoNumberBallProps {
  number: number;
  isMatched?: boolean;
  isSuperzahl?: boolean;
  isEurozahl?: boolean;
  size?: 'sm' | 'md';
}

export function LottoNumberBall({
  number,
  isMatched = false,
  isSuperzahl = false,
  isEurozahl = false,
  size = 'md'
}: LottoNumberBallProps) {
  const dimClass = size === 'sm' ? 'h-8 w-8 text-xs' : 'h-9 w-9 text-sm';

  let styleClass =
    'border-[#CBD5E1] bg-white text-[#0F172A] dark:border-[#334155] dark:bg-[#1E293B] dark:text-[#F1F5F9]';

  if (isMatched) {
    styleClass =
      'border-[#047857] bg-[#D1FAE5] text-[#047857] dark:border-[#6EE7B7] dark:bg-[#064E3B] dark:text-[#6EE7B7]';
  } else if (isSuperzahl) {
    styleClass =
      'border-[#B45309] bg-[#FEF3C7] text-[#B45309] dark:border-[#FCD34D] dark:bg-[#78350F] dark:text-[#FCD34D]';
  } else if (isEurozahl) {
    styleClass =
      'border-[#1D4ED8] bg-[#DBEAFE] text-[#0A2558] dark:border-[#93C5FD] dark:bg-[#1E3A8A] dark:text-[#DBEAFE]';
  }

  return (
    <span
      className={`font-mono-num inline-flex shrink-0 items-center justify-center rounded-full border-[1.5px] font-bold shadow-2xs ${dimClass} ${styleClass}`}
    >
      {number}
    </span>
  );
}
