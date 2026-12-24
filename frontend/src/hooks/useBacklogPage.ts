import { useState, useEffect, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import dayjs, { Dayjs } from 'dayjs';
import { toast } from 'sonner';
import { taskService } from '../services/taskService';
import { taskAttachmentService } from '../services/taskAttachmentService';
import { cycleParamValue, parseCycleParam, type CycleSelection } from '../utils/backlogCycleParam';
import { epicService } from '../services/epicService';
import { cycleService } from '../services/cycleService';
import { personService } from '../services/personService';
import { teamService } from '../services/teamService';
import { pitchService } from '../services/pitchService';
import { releaseService } from '../services/releaseService';
import timerService from '../services/timerService';
import {
  Task,
  Cycle,
  Epic,
  Person,
  Pitch,
  Release,
  Team,
  CreateTaskRequest,
  TaskStatus,
  TaskPriority,
  TaskStatistics,
  TaskCategory,
} from '../types';
import { getUserFriendlyError } from '../utils/errorMessages';
import { useProject, useAuth } from '../contexts';
import { ViewMode } from '../components/backlog';
import { KANBAN_PAGE_SIZE, pageOfFiltered, taskRequestPaging } from './backlogPaging';


// Query params owned by the backlog's filter state. Mirrored into the URL so a filtered
// backlog can be shared/bookmarked; anything else in the query string (e.g. `addSubtask`)
// is left alone.
const BACKLOG_FILTER_KEYS = ['project', 'cycle', 'epic', 'q', 'status', 'priority', 'assignee', 'creator', 'release', 'dep', 'category', 'tab', 'sortBy', 'sortOrder'];
const SORT_FIELDS = ['createdAt', 'priority', 'status', 'dueDate', 'title'] as const;
type SortField = typeof SORT_FIELDS[number];
export type EpicFilter = 'all' | 'none' | number;

/** `?epic=` → filter: missing/garbage means no epic filtering. */
export function parseEpicParam(value: string | null): EpicFilter {
  if (value === 'none') return 'none';
  const id = Number(value);
  return Number.isInteger(id) && id > 0 ? id : 'all';
}

const toIds = (values: string[]) => values.map(Number).filter((n) => Number.isInteger(n) && n > 0);

export function useBacklogPage() {
  const { t } = useTranslation();
  const [searchParams, setSearchParams] = useSearchParams();
  const { isKanbanProject, currentProject, isSwitchingProject, notifyProjectSwitchComplete, loading: projectsLoading } = useProject();
  const { user } = useAuth();

  // Data
  const [tasks, setTasks] = useState<Task[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [cycles, setCycles] = useState<Cycle[]>([]);
  // Which project `cycles` was loaded for. A new Kanban task takes its cycle from that list, so
  // creating one has to wait until it belongs to the current project.
  const [cyclesProjectId, setCyclesProjectId] = useState<number | null>(null);
  // Numbers each loadInitialData run, so a slow earlier one (typically the "All Projects" load
  // that starts before the saved project is restored) cannot overwrite a newer one.
  const initialLoadRef = useRef(0);
  const [persons, setPersons] = useState<Person[]>([]);
  const [teams, setTeams] = useState<Team[]>([]);
  const [pitches, setPitches] = useState<Pitch[]>([]);
  const [releases, setReleases] = useState<Release[]>([]);
  const [statistics, setStatistics] = useState<TaskStatistics | null>(null);
  const [subtasks, setSubtasks] = useState<Task[]>([]);

  // Loading
  const [loading, setLoading] = useState(true);
  const [tasksLoading, setTasksLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [pendingFiles, setPendingFiles] = useState<File[]>([]);
  const [exportLoading, setExportLoading] = useState(false);

  // Selection / view
  const [selectedCycle, setSelectedCycle] = useState<number | 'all'>('all');
  // Cycle from a shared link (`?cycle=`). loadInitialData normally auto-selects the project's
  // first cycle; this makes it honor the link's cycle instead, once, then fall back to normal.
  const urlCycleRef = useRef<CycleSelection | null>(parseCycleParam(searchParams.get('cycle')));
  // Category is now a filter, not primary navigation (tabs removed — see §C.1). 'all' means no
  // category filtering, matching the optional `category` param already accepted server-side.
  const [categoryFilter, setCategoryFilter] = useState<TaskCategory | 'all'>(
    () => (searchParams.get('category') as TaskCategory | null) ?? 'all',
  );
  const [tabValue, setTabValue] = useState(() => (searchParams.get('tab') === 'my' ? 'my' : 'all'));
  const [viewMode, setViewMode] = useState<ViewMode>(isKanbanProject ? 'kanban' : 'list');
  const [activeTimerTaskId, setActiveTimerTaskId] = useState<number | null>(null);

  // Kanban column visibility
  const [visibleColumns, setVisibleColumns] = useState<TaskStatus[]>([
    'BACKLOG', 'TODO', 'IN_PROGRESS', 'BLOCKED', 'IN_REVIEW', 'DONE', 'CANCELLED',
  ]);

  // Filters / sort / pagination
  // Filters are initialised from the URL so a shared backlog link opens with the same view.
  const [statusFilter, setStatusFilter] = useState<TaskStatus[]>(() => searchParams.getAll('status') as TaskStatus[]);
  const [priorityFilter, setPriorityFilter] = useState<TaskPriority[]>(() => searchParams.getAll('priority') as TaskPriority[]);
  const [assigneeFilter, setAssigneeFilter] = useState<number[]>(() => toIds(searchParams.getAll('assignee')));
  const [creatorFilter, setCreatorFilter] = useState<number[]>(() => toIds(searchParams.getAll('creator')));
  const [releaseFilter, setReleaseFilter] = useState<number | undefined>(() => toIds([searchParams.get('release') ?? ''])[0]);
  const [searchQuery, setSearchQuery] = useState(() => searchParams.get('q') ?? '');
  const [dependencyFilter, setDependencyFilter] = useState<'all' | 'blocked' | 'blocking'>(() => {
    const v = searchParams.get('dep');
    return v === 'blocked' || v === 'blocking' ? v : 'all';
  });
  // 'all' = no epic filtering, 'none' = tasks without an epic, otherwise one epic's id. Epics only
  // exist for Kanban/Scrum tasks; the filter is applied client-side like the dependency filter.
  const [epicFilter, setEpicFilter] = useState<EpicFilter>(() => parseEpicParam(searchParams.get('epic')));
  const [epics, setEpics] = useState<Epic[]>([]);
  const [excludeMode] = useState(false);
  const [sortBy, setSortBy] = useState<SortField>(() => {
    const v = searchParams.get('sortBy');
    return (SORT_FIELDS as readonly string[]).includes(v ?? '') ? v as SortField : 'createdAt';
  });
  const [sortOrder, setSortOrder] = useState<'asc' | 'desc'>(() => (searchParams.get('sortOrder') === 'asc' ? 'asc' : 'desc'));
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);

  // Bulk selection + dropdown open states
  const [selectedTaskIds, setSelectedTaskIds] = useState<Set<number>>(new Set());
  const [statusDropdownOpen, setStatusDropdownOpen] = useState(false);
  const [priorityDropdownOpen, setPriorityDropdownOpen] = useState(false);
  const [dependencyDropdownOpen, setDependencyDropdownOpen] = useState(false);
  const [assigneeDropdownOpen, setAssigneeDropdownOpen] = useState(false);

  // Dialog states
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingTask, setEditingTask] = useState<Task | null>(null);
  const [formData, setFormData] = useState<CreateTaskRequest>({
    title: '', description: '', cycleId: 0, status: 'BACKLOG', priority: 'MEDIUM',
    estimateHours: undefined, assigneeId: undefined, pairAssigneeId: undefined,
    dueDate: undefined, tags: '', category: 'PITCH_SCOPE', pitchId: undefined,
  });
  const [dueDate, setDueDate] = useState<Dayjs | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [deleteDialog, setDeleteDialog] = useState<{ open: boolean; taskId: number | null }>({ open: false, taskId: null });
  const [viewDialog, setViewDialog] = useState<{ open: boolean; task: Task | null }>({ open: false, task: null });
  const [viewHistory, setViewHistory] = useState<Task[]>([]);

  // ── Effects ───────────────────────────────────────────────────────────────────

  useEffect(() => { setViewMode(isKanbanProject ? 'kanban' : 'list'); }, [isKanbanProject]);

  useEffect(() => { loadInitialData(); loadActiveTimer(); }, []);

  // Epics exist only for Kanban/Scrum projects (tasks sit under them there), so the filter and its
  // options are loaded just for those.
  useEffect(() => {
    if (!currentProject || currentProject.projectType === 'SHAPE_UP') { setEpics([]); return; }
    let cancelled = false;
    epicService.getByProject(currentProject.id)
      .then((r) => { if (!cancelled) setEpics(r.data); })
      .catch(() => { if (!cancelled) setEpics([]); });
    return () => { cancelled = true; };
  }, [currentProject?.id, currentProject?.projectType]);

  // Fix: run loadInitialData on every project switch (including "All Projects" where currentProject is null)
  useEffect(() => { loadInitialData(); }, [currentProject?.id, isKanbanProject]);

  useEffect(() => {
    if (dialogOpen) {
      if (formData.cycleId && formData.cycleId !== 0) { loadPitchesForCycle(formData.cycleId); }
      else { loadAllPitches(); }
    }
  }, [dialogOpen, formData.cycleId]);

  // Fix: include searchQuery, releaseFilter, viewMode in deps
  useEffect(() => {
    if (isKanbanProject && currentProject) { loadTasks(); loadStatistics(); }
    else if (selectedCycle) { loadTasks(); loadStatistics(); }
    else { setTasks([]); setTotalElements(0); setTasksLoading(false); setStatistics(null); }
  }, [
    selectedCycle, currentProject?.id, isKanbanProject, viewMode,
    categoryFilter, tabValue,
    statusFilter, priorityFilter, assigneeFilter, creatorFilter, releaseFilter, searchQuery,
    excludeMode, page, rowsPerPage, sortBy, sortOrder, dependencyFilter, epicFilter,
  ]);

  // Fix: clear bulk selection when visible task set changes
  useEffect(() => {
    setSelectedTaskIds(new Set());
  }, [tasks]);

  // Centralized page-reset: switching tabs/cycle/any filter can change the result set size, so
  // always land back on page 0 rather than stranding the user on a now-empty page. Safe on
  // mount — page is already 0, so this no-ops. Replaces the scattered manual setPage(0) calls
  // that used to live in individual filter setters (and missed selectedCycle/tabValue/
  // dependencyFilter entirely).
  useEffect(() => { setPage(0); }, [
    selectedCycle, tabValue, categoryFilter, statusFilter, priorityFilter, assigneeFilter, creatorFilter,
    releaseFilter, searchQuery, dependencyFilter, epicFilter,
  ]);

  // ── Data loaders ──────────────────────────────────────────────────────────────

  const newTaskReady = !isKanbanProject || !currentProject || cyclesProjectId === currentProject.id;

  const loadInitialData = async () => {
    const run = ++initialLoadRef.current;
    const isStale = () => run !== initialLoadRef.current;
    try {
      // Fix: use project-scoped cycles when a project is selected
      const cyclesPromise = currentProject
        ? cycleService.getActiveByProject(currentProject.id)
        : cycleService.getMyActiveCycles();
      // One failing list must not empty the others: a broken people list once left the whole
      // page without cycles too, so no task could be created.
      const [cyclesResult, personsResult, teamsResult] = await Promise.allSettled([cyclesPromise, personService.getAll(), teamService.getAll()]);
      if (isStale()) return;
      const failed = [cyclesResult, personsResult, teamsResult].filter((r) => r.status === 'rejected');
      if (failed.length > 0) {
        console.error('Failed to load backlog data:', failed.map((r) => r.reason));
        toast.error(t('backlogPage.partialLoadFailed'));
      }
      if (cyclesResult.status === 'rejected') {
        // Don't leave New Task disabled for good: opening it then says what is missing.
        setCyclesProjectId(currentProject?.id ?? null);
        return;
      }
      const cyclesRes = cyclesResult.value;
      const personsRes = personsResult.status === 'fulfilled' ? personsResult.value : [];
      setCycles(cyclesRes.data);
      setCyclesProjectId(currentProject?.id ?? null);
      const currentPersonId = user?.personId;
      if (currentPersonId) {
        personsRes.sort((a: Person, b: Person) => (a.id === currentPersonId ? -1 : b.id === currentPersonId ? 1 : 0));
      }
      setPersons(personsRes);
      setTeams(teamsResult.status === 'fulfilled' ? teamsResult.value.data : []);
      const urlCycle = urlCycleRef.current;
      const urlCycleAvailable = urlCycle === 'all'
        || (urlCycle !== null && cyclesRes.data.some((c: Cycle) => c.id === urlCycle));
      if (currentProject) {
        const projectCycles = cyclesRes.data.filter((c: Cycle) => c.projectId === currentProject.id);
        if (urlCycleAvailable) {
          setSelectedCycle(urlCycle as number | 'all');
          urlCycleRef.current = null;
        } else {
          setSelectedCycle(projectCycles.length > 0 ? projectCycles[0].id : 'all');
        }
        try {
          const releasesRes = await releaseService.getByProject(currentProject.id);
          if (!isStale()) setReleases(releasesRes.data);
        } catch { if (!isStale()) setReleases([]); }
      } else {
        // Don't consume the link's cycle yet — this also runs while the project context is
        // still resolving, before the project-scoped branch above gets its turn.
        setSelectedCycle(urlCycleAvailable ? urlCycle as number | 'all' : 'all');
        setReleases([]);
      }
    } catch (error) { console.error('Failed to load data:', error); }
    finally { if (!isStale()) { setLoading(false); notifyProjectSwitchComplete(); } }
  };

  const loadActiveTimer = async () => {
    try {
      const timer = await timerService.getActiveTimer();
      setActiveTimerTaskId(timer && timer.taskId ? timer.taskId : null);
    } catch (error) { console.error('Failed to load active timer:', error); }
  };

  const applyDependencyFilter = (items: Task[]) => {
    if (dependencyFilter === 'blocked') return items.filter((t) => t.isBlocked && t.blockedByCount && t.blockedByCount > 0);
    if (dependencyFilter === 'blocking') return items.filter((t) => t.blockingTasks && t.blockingTasks.length > 0);
    return items;
  };

  const applyCommonFilters = (items: Task[]) => {
    let result = items;
    if (statusFilter.length > 0) result = result.filter((t) => excludeMode ? !statusFilter.includes(t.status) : statusFilter.includes(t.status));
    if (priorityFilter.length > 0) result = result.filter((t) => excludeMode ? !priorityFilter.includes(t.priority) : priorityFilter.includes(t.priority));
    if (assigneeFilter.length > 0) result = result.filter((t) => excludeMode ? !assigneeFilter.includes(t.assigneeId || 0) : assigneeFilter.includes(t.assigneeId || 0));
    if (creatorFilter.length > 0) result = result.filter((t) => excludeMode ? !creatorFilter.includes(t.createdById || 0) : creatorFilter.includes(t.createdById || 0));
    if (searchQuery.trim()) {
      const q = searchQuery.trim().toLowerCase();
      result = result.filter((t) => t.title.toLowerCase().includes(q) || (t.description || '').toLowerCase().includes(q));
    }
    // A subtask of an epic'd task inherits that epic on the board, so it is not "no epic".
    if (epicFilter === 'none') result = result.filter((t) => !t.epicId && !t.parentEpicId);
    else if (epicFilter !== 'all') result = result.filter((t) => t.epicId === epicFilter);
    return applyDependencyFilter(result);
  };

  // Filters that only run in the browser (never sent to the server), so the server's totalElements
  // does not reflect them and the count falls back to the filtered array's length.
  // The release filter is NOT one of them: it is sent to the server (`releaseId`), because filtering
  // one page of 10 in the browser showed only the matches that happened to be on that page.
  const clientSideFilterActive = dependencyFilter !== 'all' || epicFilter !== 'all';

  const loadTasks = async () => {
    // 'all' means no server-side category filtering — matches the optional `category` param
    // every endpoint below already accepts (undefined = all categories).
    const categoryParam = categoryFilter !== 'all' ? categoryFilter : undefined;

    if (isKanbanProject && currentProject) {
      setTasksLoading(true);
      const timeout = setTimeout(() => setTasksLoading(false), 10000);
      try {
        // Kanban has no Pitch concept — the category tabs never applied here even before the
        // category filter replaced them (see §C.1). Large unpaginated fetch so all Kanban
        // columns are populated, then the category filter (if any) is applied client-side
        // alongside the other common filters.
        // When status/priority/assignee/creator filters are active, route through the
        // project-scoped filter endpoint so they're applied server-side (not just to the
        // KANBAN_PAGE_SIZE-capped page) — see the analogous cycle-scoped branch below.
        const hasServerFilters = statusFilter.length > 0 || priorityFilter.length > 0
          || assigneeFilter.length > 0 || creatorFilter.length > 0 || !!releaseFilter;
        const response = hasServerFilters
          ? await taskService.getByProjectIdWithFilters(
              currentProject.id,
              statusFilter.length > 0 ? statusFilter : undefined,
              priorityFilter.length > 0 ? priorityFilter : undefined,
              assigneeFilter.length > 0 ? assigneeFilter : undefined,
              creatorFilter.length > 0 ? creatorFilter : undefined,
              undefined, excludeMode, 0, KANBAN_PAGE_SIZE, sortBy, sortOrder, releaseFilter,
            )
          : await taskService.getByProjectIdPaged(
              currentProject.id, 0, KANBAN_PAGE_SIZE, sortBy, sortOrder,
            );
        let filtered = applyCommonFilters(response?.data?.content || []);
        if (categoryParam) filtered = filtered.filter((t) => (t.category || 'PITCH_SCOPE') === categoryParam);
        if (tabValue === 'my' && user?.personId) filtered = filtered.filter((t) => t.assigneeId === user.personId);
        setTasks(filtered);
        // dependencyFilter is applied client-side only — fall back to the filtered length so
        // the count doesn't reflect the server's unfiltered total.
        setTotalElements(
          clientSideFilterActive
            ? filtered.length
            : (response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0),
        );
      } catch (error) { console.error('Failed to load project tasks:', error); setTasks([]); setTotalElements(0); }
      finally { clearTimeout(timeout); setTasksLoading(false); }
      return;
    }

    if (!selectedCycle) { setTasks([]); setTotalElements(0); setTasksLoading(false); return; }
    // Board/Gantt/calendar views have no pager, so they load the whole set instead of the list's page.
    // So does the list while a browser-only filter is on; it is then paged here (showFiltered).
    const { page: reqPage, size: reqSize } = taskRequestPaging(viewMode, page, rowsPerPage, clientSideFilterActive);
    // The server's totalElements is only right when it applied every filter itself; with a
    // browser-only filter on, the count and the visible page come from the filtered set.
    const showFiltered = (items: Task[], serverTotal: number) => {
      if (!clientSideFilterActive) { setTasks(items); setTotalElements(serverTotal); return; }
      setTasks(pageOfFiltered(items, viewMode, page, rowsPerPage));
      setTotalElements(items.length);
    };
    setTasksLoading(true);
    const timeout = setTimeout(() => setTasksLoading(false), 10000);
    try {
      let response: any;

      // Server-side search: when query ≥ 3 chars, hit /tasks/search (status/priority/assignee/
      // creator are applied server-side so they aren't lost beyond the 500-row cap) then filter
      // cycle/category/tab locally, since /tasks/search has no cycle scoping.
      if (searchQuery.trim().length >= 3) {
        response = await taskService.search(
          searchQuery.trim(), 0, 500, sortBy, sortOrder, categoryParam,
          statusFilter.length > 0 ? statusFilter : undefined,
          priorityFilter.length > 0 ? priorityFilter : undefined,
          assigneeFilter.length > 0 ? assigneeFilter : undefined,
          creatorFilter.length > 0 ? creatorFilter : undefined,
          excludeMode, releaseFilter,
        );
        let results: Task[] = response?.data?.content || [];
        if (selectedCycle !== 'all') results = results.filter((t) => t.cycleId === selectedCycle);
        if (tabValue === 'my' && user?.personId) results = results.filter((t) => t.assigneeId === user.personId);
        results = applyDependencyFilter(results);
        setTasks(results);
        setTotalElements(results.length);
        return;
      }

      if (tabValue === 'my') {
        const statuses = statusFilter.length > 0 ? statusFilter : undefined;
        const priorities = priorityFilter.length > 0 ? priorityFilter : undefined;
        const assignees = assigneeFilter.length > 0 ? assigneeFilter : undefined;
        const creators = creatorFilter.length > 0 ? creatorFilter : undefined;
        if (selectedCycle === 'all') {
          response = await taskService.getMy(reqPage, reqSize, sortBy, sortOrder, categoryParam,
            statuses, priorities, assignees, creators, excludeMode, releaseFilter);
        } else {
          response = await taskService.getMyByCycle(selectedCycle, reqPage, reqSize, sortBy, sortOrder, categoryParam,
            statuses, priorities, assignees, creators, excludeMode, releaseFilter);
        }
        showFiltered(
          applyCommonFilters(response?.data?.content || []),
          response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0,
        );
      } else if (selectedCycle === 'all') {
        response = await taskService.getAll(reqPage, reqSize, sortBy, sortOrder, categoryParam,
          statusFilter.length > 0 ? statusFilter : undefined,
          priorityFilter.length > 0 ? priorityFilter : undefined,
          assigneeFilter.length > 0 ? assigneeFilter : undefined,
          creatorFilter.length > 0 ? creatorFilter : undefined,
          excludeMode, releaseFilter);
        showFiltered(
          applyCommonFilters(response?.data?.content || []),
          response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0,
        );
      } else if (statusFilter.length > 0 || priorityFilter.length > 0 || assigneeFilter.length > 0 || creatorFilter.length > 0 || releaseFilter) {
        response = await taskService.getWithFilters(selectedCycle, statusFilter.length > 0 ? statusFilter : undefined, priorityFilter.length > 0 ? priorityFilter : undefined, assigneeFilter.length > 0 ? assigneeFilter : undefined, creatorFilter.length > 0 ? creatorFilter : undefined, categoryParam, excludeMode, reqPage, reqSize, sortBy, sortOrder, releaseFilter);
        showFiltered(
          applyCommonFilters(response?.data?.content || []),
          response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0,
        );
      } else if (categoryParam) {
        response = await taskService.getByCycleIdAndCategory(selectedCycle, categoryParam, reqPage, reqSize, sortBy, sortOrder);
        showFiltered(
          applyCommonFilters(response?.data?.content || []),
          response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0,
        );
      } else {
        response = await taskService.getByCycleId(selectedCycle, reqPage, reqSize, sortBy, sortOrder);
        showFiltered(
          applyCommonFilters(response?.data?.content || []),
          response?.data?.page?.totalElements ?? response?.data?.totalElements ?? 0,
        );
      }
    } catch (error) { console.error('Failed to load tasks:', error); setTasks([]); setTotalElements(0); }
    finally { clearTimeout(timeout); setTasksLoading(false); }
  };

  const loadStatistics = async () => {
    if (isKanbanProject || selectedCycle === 'all') {
      if (!currentProject) { setStatistics(null); return; }
      try { const r = await taskService.getStatisticsByProjectId(currentProject.id); setStatistics(r.data); }
      catch (error) { console.error('Failed to load project statistics:', error); }
      return;
    }
    if (!selectedCycle) { setStatistics(null); return; }
    try { const r = await taskService.getStatisticsByCycleId(selectedCycle); setStatistics(r.data); }
    catch (error) { console.error('Failed to load statistics:', error); }
  };

  const loadPitchesForCycle = async (cycleId: number) => {
    try { const r = await pitchService.getByCycleId(cycleId); setPitches(r.data); }
    catch { setPitches([]); }
  };

  const loadAllPitches = async () => {
    try { const r = await pitchService.getMyPitches(); setPitches(r.data); }
    catch { setPitches([]); }
  };

  // ── Handlers ──────────────────────────────────────────────────────────────────

  const handleToggleColumn = (status: TaskStatus) => {
    setVisibleColumns(prev =>
      prev.includes(status) ? prev.filter(s => s !== status) : [...prev, status],
    );
  };

  // Toggle single status in filter (matches new BacklogFilters interface)
  // Page reset is handled by the centralized effect above (statusFilter is in its deps).
  const handleToggleStatusFilter = (status: TaskStatus) => {
    setStatusFilter(prev =>
      prev.includes(status) ? prev.filter(s => s !== status) : [...prev, status],
    );
  };

  // Toggle single priority in filter (matches new BacklogFilters interface)
  // Page reset is handled by the centralized effect above (priorityFilter is in its deps).
  const handleTogglePriorityFilter = (priority: TaskPriority) => {
    setPriorityFilter(prev =>
      prev.includes(priority) ? prev.filter(p => p !== priority) : [...prev, priority],
    );
  };

  // Page reset is handled by the centralized effect above (assigneeFilter is in its deps).
  const handleToggleAssigneeFilter = (personId: number) => {
    setAssigneeFilter(prev =>
      prev.includes(personId) ? prev.filter(id => id !== personId) : [...prev, personId],
    );
  };

  // Page reset is handled by the centralized effect above (creatorFilter is in its deps).
  const handleToggleCreatorFilter = (personId: number) => {
    setCreatorFilter(prev =>
      prev.includes(personId) ? prev.filter(id => id !== personId) : [...prev, personId],
    );
  };

  const handlePitchChange = (pitchId: string) => {
    const pitch = pitchId === 'none' ? undefined : Number(pitchId);
    setFormData({ ...formData, pitchId: pitch });
  };

  const handleCategoryFilterChange = (category: TaskCategory | 'all') => {
    setCategoryFilter(category);
  };

  const handleOpenDialog = (task?: Task) => {
    if (task) {
      setEditingTask(task);
      // Fix: include pitchId and parentTaskId when editing
      setFormData({
        title: task.title,
        description: task.description || '',
        cycleId: task.cycleId,
        // Cycle-less tasks (Shape Up Debt/Improvement backlog items, or any pitch-linked task
        // whose pitch hasn't been bet to a cycle yet) carry a direct project reference instead.
        projectId: !task.cycleId ? task.projectId : undefined,
        status: task.status,
        priority: task.priority,
        estimateHours: task.estimateHours,
        actualHours: task.actualHours,
        teamId: task.teamId,
        assigneeId: task.assigneeId,
        pairAssigneeId: task.pairAssigneeId,
        dueDate: task.dueDate,
        tags: task.tags || '',
        category: task.category,
        pitchId: task.pitchId,
        parentTaskId: task.parentTaskId,
        epicId: task.epicId ?? undefined,
      });
      setDueDate(task.dueDate ? dayjs(task.dueDate) : null);
    } else {
      if (!newTaskReady) return;
      // No task ever requires a cycle at creation anymore — a task's cycle is now purely
      // derived server-side from being linked to a pitch (see §B.5). Kanban projects are the
      // one exception: they have no visible cycle picker and no Pitch concept, so their tasks
      // still need a cycle attached under the hood — keep that hidden derivation as-is.
      let cycleIdToUse: number | undefined;
      if (isKanbanProject && currentProject) {
        const projectCycles = cycles.filter(c => c.projectId === currentProject.id);
        if (projectCycles.length > 0) { cycleIdToUse = projectCycles[0].id; } else { toast.error(t('backlogPage.noDefaultCycle')); return; }
      }
      setEditingTask(null);
      setFormData({
        title: '', description: '', cycleId: cycleIdToUse,
        projectId: cycleIdToUse === undefined && currentProject ? currentProject.id : undefined,
        status: 'BACKLOG', priority: 'MEDIUM', estimateHours: undefined, assigneeId: undefined, pairAssigneeId: undefined, dueDate: undefined, tags: '', pitchId: undefined,
      });
      setDueDate(null);
    }
    setPendingFiles([]);
    setDialogOpen(true);
  };

  const handleCloseDialog = () => { setDialogOpen(false); setEditingTask(null); setFieldErrors({}); setPendingFiles([]); };

  const handleAddSubTask = (parentTask: Task) => {
    setFormData({
      title: '', description: '', cycleId: parentTask.cycleId,
      // Parent tasks can be cycle-less (Shape Up Debt/Improvement backlog items, or a
      // pitch-linked task whose pitch hasn't been bet yet) — carry the project reference
      // through so the subtask isn't left with neither.
      projectId: !parentTask.cycleId ? parentTask.projectId : undefined,
      parentTaskId: parentTask.id, pitchId: parentTask.pitchId, status: 'TODO', priority: 'MEDIUM', estimateHours: undefined, assigneeId: undefined, pairAssigneeId: undefined, dueDate: undefined, tags: '', category: parentTask.category || 'PITCH_SCOPE',
    });
    setDueDate(null);
    setEditingTask(null);
    setPendingFiles([]);
    setDialogOpen(true);
  };

  // Keep the URL in sync with the filters so the address bar is always a shareable link to this
  // exact filtered view. `project` is included because cycle/assignee ids are project-scoped —
  // ProjectContext reads it on load, so the recipient lands in the right project first.
  // Skipped until the project context has resolved: it reads `?project=` from the URL only
  // after its own async load, so rewriting the URL before then would strip the link's project.
  useEffect(() => {
    if (projectsLoading || loading) return;
    setSearchParams((prev) => {
      const next = new URLSearchParams();
      prev.forEach((v, k) => { if (!BACKLOG_FILTER_KEYS.includes(k)) next.append(k, v); });
      if (currentProject?.id) next.set('project', String(currentProject.id));
      const cycleParam = cycleParamValue(selectedCycle, isKanbanProject);
      if (cycleParam) next.set('cycle', cycleParam);
      if (searchQuery) next.set('q', searchQuery);
      statusFilter.forEach((v) => next.append('status', v));
      priorityFilter.forEach((v) => next.append('priority', v));
      assigneeFilter.forEach((v) => next.append('assignee', String(v)));
      creatorFilter.forEach((v) => next.append('creator', String(v)));
      if (dependencyFilter !== 'all') next.set('dep', dependencyFilter);
      if (epicFilter !== 'all') next.set('epic', String(epicFilter));
      if (releaseFilter) next.set('release', String(releaseFilter));
      if (categoryFilter !== 'all') next.set('category', categoryFilter);
      if (tabValue === 'my') next.set('tab', 'my');
      if (sortBy !== 'createdAt') next.set('sortBy', sortBy);
      if (sortOrder !== 'desc') next.set('sortOrder', sortOrder);
      return next.toString() === prev.toString() ? prev : next;
    }, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [projectsLoading, loading, currentProject?.id, isKanbanProject, selectedCycle, searchQuery, statusFilter, priorityFilter, assigneeFilter,
    creatorFilter, dependencyFilter, epicFilter, releaseFilter, categoryFilter, tabValue, sortBy, sortOrder]);

  const handleCopyShareLink = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      toast.success(t('common.linkCopied'));
    } catch {
      toast.error(t('common.copyFailed', 'Could not copy the link'));
    }
  };

  // Deep-link from TaskDetailPage's "Add subtask" CTA: /backlog?addSubtask=<parentTaskId>
  useEffect(() => {
    const addSubtaskParam = searchParams.get('addSubtask');
    if (!addSubtaskParam) return;
    const parentTaskId = Number(addSubtaskParam);
    if (!parentTaskId) return;
    taskService.getById(parentTaskId)
      .then((r) => handleAddSubTask(r.data))
      .catch((error) => console.error('Failed to load parent task for subtask creation:', error))
      .finally(() => {
        const next = new URLSearchParams(searchParams);
        next.delete('addSubtask');
        setSearchParams(next, { replace: true });
      });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams]);

  const handleSort = (field: 'createdAt' | 'priority' | 'status' | 'dueDate' | 'title') => {
    if (sortBy === field) { setSortOrder(sortOrder === 'asc' ? 'desc' : 'asc'); } else { setSortBy(field); setSortOrder('desc'); }
  };

  const handleStartTimer = async (task: Task) => {
    try {
      await timerService.startTimer({ taskId: task.id, note: `Working on: ${task.title}` });
      setActiveTimerTaskId(task.id);
      await loadActiveTimer();
      toast.success(t('backlogPage.timerStarted'));
    } catch (error: any) { toast.error(error.response?.data?.message || 'Failed to start timer'); }
  };

  const handleTimerStopped = () => {
    setActiveTimerTaskId(null);
    loadTasks();
    if (isKanbanProject || selectedCycle !== 'all') loadStatistics();
  };

  const handleViewTask = async (task: Task, addToHistory = true) => {
    if (addToHistory && viewDialog.task) setViewHistory([...viewHistory, viewDialog.task]);
    setViewDialog({ open: true, task });
    try { const r = await taskService.getSubTasks(task.id); setSubtasks(r.data); }
    catch { setSubtasks([]); }
  };

  const handleViewBack = () => {
    if (viewHistory.length > 0) {
      const previousTask = viewHistory[viewHistory.length - 1];
      setViewHistory(viewHistory.slice(0, -1));
      handleViewTask(previousTask, false);
    }
  };

  const handleCloseViewDialog = () => { setViewDialog({ open: false, task: null }); setViewHistory([]); };

  const validateTaskForm = (): boolean => {
    const errors: Record<string, string> = {};
    if (!formData.title.trim()) { errors.title = t('backlogPage.titleRequired'); }
    else if (formData.title.trim().length < 3) { errors.title = t('backlogPage.titleMinLength'); }
    if (formData.estimateHours !== undefined && formData.estimateHours < 0) { errors.estimateHours = t('backlogPage.estimatePositive'); }
    if (formData.actualHours !== undefined && formData.actualHours < 0) { errors.actualHours = t('backlogPage.actualPositive'); }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSaveTask = async () => {
    if (!validateTaskForm()) return;
    try {
      setSaving(true);
      const data: CreateTaskRequest = { ...formData, dueDate: dueDate ? dueDate.format('YYYY-MM-DD') : undefined };
      if (editingTask) {
        await taskService.update(editingTask.id, data);
        // A null epicId on update means "unchanged", so clearing the epic needs its own call.
        if (editingTask.epicId && !data.epicId) {
          await taskService.setEpic(editingTask.id, null);
        }
        toast.success(t('backlogPage.taskUpdated'));
      } else {
        // Don't send category on create — the backend already derives PITCH_SCOPE vs
        // DEBT_IMPROVEMENT from whether pitchId is set (there's no category tab to seed this
        // from anymore, see §C.1).
        delete data.category;
        const created = await taskService.create(data);
        toast.success(t('backlogPage.taskCreated'));
        // Attachments need the task id, so they go up right after the task is created. The task
        // itself is saved either way; any file that fails is reported by name.
        const failed: string[] = [];
        for (const file of pendingFiles) {
          try {
            await taskAttachmentService.uploadAttachment(created.data.id, file);
          } catch {
            failed.push(file.name);
          }
        }
        if (failed.length > 0) {
          toast.error(t('attachments.someFailed', { files: failed.join(', ') }));
        }
      }
      handleCloseDialog(); loadTasks(); loadStatistics();
    } catch (error: any) { toast.error(getUserFriendlyError(error)); }
    finally { setSaving(false); }
  };

  const handleDeleteTask = async () => {
    if (!deleteDialog.taskId) return;
    try {
      await taskService.delete(deleteDialog.taskId);
      toast.success(t('backlogPage.taskDeleted'));
      setDeleteDialog({ open: false, taskId: null });
      loadTasks(); loadStatistics();
    } catch (error: any) { toast.error(getUserFriendlyError(error)); }
  };

  const handleQuickStatusChange = async (taskId: number, newStatus: TaskStatus) => {
    try { await taskService.updateStatus(taskId, newStatus); toast.success(t('backlogPage.statusUpdated')); loadTasks(); loadStatistics(); }
    catch (error: any) { toast.error(getUserFriendlyError(error)); }
  };

  const handleQuickPriorityChange = async (taskId: number, newPriority: TaskPriority) => {
    try { await taskService.updatePriority(taskId, newPriority); toast.success(t('backlogPage.priorityUpdated')); loadTasks(); loadStatistics(); }
    catch (error: any) { toast.error(getUserFriendlyError(error)); }
  };

  const handleQuickAssigneeChange = async (taskId: number, assigneeId: number | null) => {
    try { await taskService.updateAssignee(taskId, assigneeId); toast.success(t('backlogPage.assigneeUpdated')); loadTasks(); }
    catch (error: any) { toast.error(getUserFriendlyError(error)); }
  };

  /**
   * Optimistically update local task order after a drag-to-reorder.
   * Called by BacklogTaskTable before the API request is made.
   */
  const handleReorder = (reorderedTasks: Task[]) => {
    setTasks(reorderedTasks);
  };

  // Page reset is handled by the centralized effect above (all of these are in its deps).
  const handleClearFilters = () => {
    setStatusFilter([]); setPriorityFilter([]); setAssigneeFilter([]); setCreatorFilter([]);
    setDependencyFilter('all'); setEpicFilter('all'); setReleaseFilter(undefined); setSearchQuery('');
  };

  const handleExportCsv = async () => {
    if (!currentProject) return;
    const hasCycle = typeof selectedCycle === 'number';
    setExportLoading(true);
    try {
      const response = await taskService.exportTasks({
        projectId: hasCycle ? undefined : currentProject.id,
        cycleId: hasCycle ? selectedCycle : undefined,
        statuses: statusFilter.length > 0 ? statusFilter : undefined,
        priorities: priorityFilter.length > 0 ? priorityFilter : undefined,
        assigneeIds: assigneeFilter.length > 0 ? assigneeFilter : undefined,
        creatorIds: creatorFilter.length > 0 ? creatorFilter : undefined,
        releaseId: releaseFilter,
        category: categoryFilter !== 'all' ? categoryFilter : undefined,
      });
      const blob = new Blob([response.data as unknown as BlobPart], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = hasCycle
        ? `tasks-cycle${selectedCycle}-${new Date().toISOString().slice(0, 10)}.csv`
        : `tasks-${currentProject.id}-${new Date().toISOString().slice(0, 10)}.csv`;
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      URL.revokeObjectURL(url);
      toast.success(t('backlogPage.exportSuccess'));
    } catch (error: any) {
      toast.error(getUserFriendlyError(error));
    } finally {
      setExportLoading(false);
    }
  };

  // ── Derived values ────────────────────────────────────────────────────────────

  // Category tabs are gone (see §C.1) — the page always shows one merged task list now,
  // with category available as a filter in BacklogFilters instead of primary navigation.
  const categoryTitle = t('backlogPage.allTasks');
  const categoryDescription = t('backlogPage.categoryDescription.allTasks');

  const hasActiveFilters = statusFilter.length > 0 || priorityFilter.length > 0
    || assigneeFilter.length > 0 || creatorFilter.length > 0
    || dependencyFilter !== 'all' || epicFilter !== 'all' || !!releaseFilter || !!searchQuery;

  return {
    // State
    tasks, totalElements, cycles, persons, teams, pitches, releases, statistics, subtasks,
    loading, tasksLoading, saving, exportLoading,
    selectedCycle, setSelectedCycle,
    categoryFilter,
    tabValue, setTabValue,
    viewMode, setViewMode,
    activeTimerTaskId,
    visibleColumns,
    statusFilter, setStatusFilter,
    priorityFilter, setPriorityFilter,
    assigneeFilter, setAssigneeFilter,
    creatorFilter, setCreatorFilter,
    releaseFilter, setReleaseFilter,
    searchQuery, setSearchQuery,
    dependencyFilter, setDependencyFilter,
    epicFilter, setEpicFilter, epics,
    sortBy, sortOrder,
    page, setPage,
    rowsPerPage, setRowsPerPage,
    selectedTaskIds, setSelectedTaskIds,
    statusDropdownOpen, setStatusDropdownOpen,
    priorityDropdownOpen, setPriorityDropdownOpen,
    dependencyDropdownOpen, setDependencyDropdownOpen,
    assigneeDropdownOpen, setAssigneeDropdownOpen,
    hasActiveFilters,
    dialogOpen, setDialogOpen,
    editingTask,
    formData, setFormData,
    dueDate, setDueDate,
    fieldErrors,
    deleteDialog, setDeleteDialog,
    viewDialog, setViewDialog,
    viewHistory,
    isKanbanProject,
    pendingFiles, setPendingFiles,
    isSwitchingProject,
    currentProject,

    // Handlers
    handleCopyShareLink,
    handleToggleColumn,
    handleToggleStatusFilter,
    handleTogglePriorityFilter,
    handleToggleAssigneeFilter,
    handleToggleCreatorFilter,
    handlePitchChange,
    handleCategoryFilterChange,
    handleOpenDialog,
    newTaskReady,
    handleCloseDialog,
    handleAddSubTask,
    handleSort,
    handleStartTimer,
    handleTimerStopped,
    handleViewTask,
    handleViewBack,
    handleCloseViewDialog,
    handleSaveTask,
    handleDeleteTask,
    handleQuickStatusChange,
    handleQuickPriorityChange,
    handleQuickAssigneeChange,
    handleReorder,
    handleClearFilters,
    handleExportCsv,
    loadTasks,

    // Derived
    categoryTitle,
    categoryDescription,
  };
}
