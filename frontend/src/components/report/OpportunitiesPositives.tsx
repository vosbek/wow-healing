import { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { ChevronDown, ChevronRight, CheckCircle, Lightbulb } from 'lucide-react';
import type { HealerOpportunitiesDto } from '../../types/api';
import { HEALER_COLORS, type HealerSpec } from '../../lib/colors';

interface OpportunitiesPositivesProps {
  healerOpportunities: HealerOpportunitiesDto[];
}

function HealerAccordion({ healer }: { healer: HealerOpportunitiesDto }) {
  const [isOpen, setIsOpen] = useState(false);
  const specConfig = HEALER_COLORS[healer.specName as HealerSpec];
  const label = specConfig?.label ?? healer.specName;

  return (
    <div className="rounded-lg bg-stone-900 border border-stone-800 overflow-hidden">
      <button
        type="button"
        onClick={() => setIsOpen((v) => !v)}
        aria-expanded={isOpen}
        className="w-full flex items-center gap-2 px-4 py-3 text-left hover:bg-stone-800/50 transition-colors"
      >
        {isOpen ? (
          <ChevronDown className="w-4 h-4 text-stone-400 flex-shrink-0" />
        ) : (
          <ChevronRight className="w-4 h-4 text-stone-400 flex-shrink-0" />
        )}
        <span className="text-sm font-medium text-stone-200">
          {healer.healerName}
        </span>
        <span
          className="text-xs px-2 py-0.5 rounded-full"
          style={{
            backgroundColor: specConfig
              ? `${specConfig.color}20`
              : 'rgb(68 64 60 / 0.5)',
            color: specConfig?.color ?? '#a8a29e',
          }}
        >
          {label}
        </span>
      </button>

      <AnimatePresence initial={false}>
        {isOpen && (
          <motion.div
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2, ease: 'easeInOut' }}
            className="overflow-hidden"
          >
            <div className="px-4 pb-4 space-y-3">
              {healer.positives.length > 0 && (
                <div className="space-y-1">
                  <h4 className="text-xs font-medium text-emerald-400 uppercase tracking-wider">
                    Strengths
                  </h4>
                  <ul className="space-y-1">
                    {healer.positives.map((item, i) => (
                      <li
                        key={i}
                        className="flex items-start gap-2 text-sm text-stone-300 bg-emerald-500/5 rounded px-2 py-1.5"
                      >
                        <CheckCircle className="w-4 h-4 text-emerald-400 flex-shrink-0 mt-0.5" />
                        {item}
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {healer.opportunities.length > 0 && (
                <div className="space-y-1">
                  <h4 className="text-xs font-medium text-amber-400 uppercase tracking-wider">
                    Growth Areas
                  </h4>
                  <ul className="space-y-1">
                    {healer.opportunities.map((item, i) => (
                      <li
                        key={i}
                        className="flex items-start gap-2 text-sm text-stone-300 bg-amber-500/5 rounded px-2 py-1.5"
                      >
                        <Lightbulb className="w-4 h-4 text-amber-400 flex-shrink-0 mt-0.5" />
                        {item}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

export default function OpportunitiesPositives({
  healerOpportunities,
}: OpportunitiesPositivesProps) {
  return (
    <div className="space-y-2">
      <h3 className="text-sm font-medium text-stone-300 mb-2">
        Opportunities &amp; Positives
      </h3>
      {healerOpportunities.map((healer) => (
        <HealerAccordion key={healer.healerName} healer={healer} />
      ))}
    </div>
  );
}
