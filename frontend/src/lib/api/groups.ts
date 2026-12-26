import type { components } from "./generated/classroom";
import { apiFetch, withFallback } from "./http";

type Schemas = components["schemas"];

export type Group = Schemas["Group"];
export type NewGroup = Schemas["NewGroup"];
export type GroupUpdate = Schemas["GroupUpdate"];

export function fetchGroups(): Promise<Group[]> {
  return withFallback(apiFetch<Group[]>("/groups"), [], "Error fetching groups");
}

export function fetchGroupById(id: string): Promise<Group | null> {
  return withFallback(apiFetch<Group>(`/groups/${id}`), null, "Error fetching group");
}

export function createGroup(group: NewGroup): Promise<Group> {
  return apiFetch<Group>("/groups", { method: "POST", body: group });
}

export function updateGroup(id: string, updates: GroupUpdate): Promise<Group> {
  return apiFetch<Group>(`/groups/${id}`, { method: "PATCH", body: updates });
}

/** Deletes a group; its members stay as individual students. */
export function deleteGroup(id: string): Promise<void> {
  return apiFetch<void>(`/groups/${id}`, { method: "DELETE" });
}
