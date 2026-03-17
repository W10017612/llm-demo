export interface RepoRegisterRequest {
  repoName: string;
  description: string;
  team: string;
  openApiJson: unknown;
}

export interface RepoRegisterResponse {
  repoName: string;
  documentCount: number;
}

export interface RepoListItem {
  repoName: string;
  description: string;
  team: string;
  documentCount: number;
}

export interface QueryRequest {
  question: string;
  repoName?: string;
  responseType?: 'json' | 'text';
}

export interface EndpointInfo {
  repoName: string;
  method: string;
  path: string;
  summary: string;
  description: string;
}

export interface QueryResponse {
  answer: string;
  endpoints: EndpointInfo[];
}

export interface ApiError {
  error: string;
}
