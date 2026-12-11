# Setup report (git hygiene, 2026-11-12)

## Commands run
- Read-only: pwd, git status, git branch -a -vv, git worktree list, git stash list, git log --oneline -3 master
- git fetch origin; git log --oneline origin/master..master (empty); git log origin/master..short_term_reversal; git diff --stat origin/short_term_reversal short_term_reversal
- git bundle create ../stockbot_backup_20261112_2254.bundle --all
- git branch backup_short_term_reversal_local short_term_reversal
- git branch backup_pullback_uptrend_local pullback_uptrend
- mkdir ../StockBot_untracked_parking; mv Claude_Docs/SHORT_TERM_REVERSAL_STAGE1_REPORT.md there
- git switch master; git pull --ff-only origin master (HEAD == origin/master == de36639)
- git worktree add ../StockBot_wt_reversal -B short_term_reversal origin/short_term_reversal
- pullback worktree: git fetch, git status, rev-parse only (unchanged)
- stat / certutil -hashfile on finsight.db

## Worktrees
| Folder | Branch | HEAD |
|---|---|---|
| F:/Projects/Ravi/StockBot | master | de36639 |
| F:/Projects/Ravi/StockBot_wt_reversal | short_term_reversal | f2310a6 |
| F:/Projects/Ravi/StockBot_wt_pullback | pullback_uptrend | f5300aa |
| F:/Projects/Ravi/StockBot_wt_lowvol (untouched) | low_volatility | e5b36b8 |
| F:/Projects/Ravi/StockBot_wt_trend100 (untouched) | trend_breakout_100d | e8870c9 |

## Local reversal branch check (old a359f18 chain)
- 7f9efb0 and 72ab050 touch only low_volatility files (strategy, tests, brief, script).
- 46a4f64 and a359f18 are reversal work; same content is in origin/short_term_reversal (1dcc678, 0776bc3).
- Diff vs origin differs only in low_volatility files plus the report, which exists in origin and was untracked locally.
- Original local branch preserved as backup_short_term_reversal_local (a359f18).

## Backups
- Bundle: F:/Projects/Ravi/stockbot_backup_20261112_2254.bundle (14,647,024 bytes)
- Branches: backup_short_term_reversal_local, backup_pullback_uptrend_local

## Reversal worktree checks
- status clean; log origin/master..HEAD = 1dcc678, 0776bc3, f2310a6; changed files are all reversal files.

## Pullback worktree
- clean, HEAD f5300aa == origin/pullback_uptrend.

## Database
- Path: F:\Projects\Ravi\StockBot\finsight.db (repo root of main folder)
- Size: 3432767488 bytes (matches)
- SHA256: dcade46506518a25d35f220e7e3b5b35d53c349362308ee42888cd9615ceb752 (matches)
- STOCKBOT_DB was not set in this shell.
- Value to use in each worktree session: `F:\Projects\Ravi\StockBot\finsight.db`
- The file was not modified or copied.

## Final check
- Main folder branch: master.
- master:tests/unit/test_near_52w_high_strategy.py line 252 uses B.APPROVED_STRATEGY_IDS (fix present).

## Unexpected / notes
- Main folder was on short_term_reversal and was that branch's only worktree; the local branch had low_volatility commits mixed in.
- Pullback, lowvol and trend100 worktrees already existed.
- Initial `git fetch` brought master from 055c703 to de36639 (the earlier "behind 33" was a stale tracking ref).
- Parked file: F:/Projects/Ravi/StockBot_untracked_parking/SHORT_TERM_REVERSAL_STAGE1_REPORT.md (origin's tracked copy is in the reversal worktree).
- docs/data_audit/* untracked files remain in the main folder. This report is untracked and uncommitted. Nothing pushed.
