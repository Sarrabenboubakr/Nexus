import { cn } from '../../utils/cn';

export function NexucLogo({
  size = 'md',
  showText = true,
  inverted = false,
}: {
  size?: 'sm' | 'md' | 'lg';
  showText?: boolean;
  inverted?: boolean;
}) {
  const box = size === 'sm' ? 'h-7 w-7 rounded-lg' : size === 'lg' ? 'h-10 w-10 rounded-xl' : 'h-8 w-8 rounded-lg';
  const icon = size === 'sm' ? 'h-4 w-4' : size === 'lg' ? 'h-5 w-5' : 'h-[18px] w-[18px]';
  const textSize = size === 'sm' ? 'text-base' : size === 'lg' ? 'text-2xl' : 'text-lg';

  return (
    <span className="inline-flex items-center gap-2.5 select-none">
      <span
        className={cn(
          'inline-flex items-center justify-center bg-gradient-to-br from-blue-600 to-indigo-600 text-white shadow-sm shrink-0',
          box,
        )}
      >
        <svg viewBox="0 0 24 24" fill="none" className={icon} stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round">
          <path d="M5 19V5l7 7 7-7v14" />
        </svg>
      </span>
      {showText && (
        <span
          className={cn(
            'font-display font-extrabold tracking-[-0.03em]',
            textSize,
            inverted ? 'text-white' : 'text-ink',
          )}
        >
          NEXUC
        </span>
      )}
    </span>
  );
}
