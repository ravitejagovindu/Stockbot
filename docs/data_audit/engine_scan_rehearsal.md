# Engine-path scan (rehearsal)

Database: `C:/Users/ravit/AppData/Local/Temp/claude/02ca8bb3de4e43f2/12d280e4-1f6d-4861-bf0d-b2bd814228e2/scratchpad/rehearsal2/r.db`.  Adjusted with `engine_core.adjustments.get_adjusted_series` from `corporate_actions_log` rows keyed by lake symbol.

Names scanned: 1607.

```
large moves before adjustment : 764
large moves after adjustment  : 267
  removed by adjusting        : 499
  created by adjusting        : 2
```

Remaining by category:

```
category
after_gap_in_EQ_series     209
near_unadjusted_event       40
residual_no_explanation     18
```

Equivalence with `build_candidate_dicts` (the candidate path itself): 120 (symbol, eval_date) samples, 0 mismatches.
