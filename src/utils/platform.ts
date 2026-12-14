import { invoke } from "@tauri-apps/api/core";

export const isAndroid = (): boolean =>
  typeof window !== "undefined" && (window as any).pyreSaf !== undefined;

declare global {
  interface Window {
    __pyreOnSafFolderSelected?: (uri: string) => void;
    pyreSaf?: {
      pickFolder(): string;
      registerUri(key: string, uri: string): void;
      listDirectory(uri: string): string;
      readFile(uri: string): string;
      writeFile(uri: string, content: string): void;
      createFile(uri: string, name: string): void;
      createDirectory(uri: string, name: string): void;
      deletePath(uri: string): void;
    };
  }
}

export interface FileEntry {
  name: string;
  path: string;
  relative_path: string;
  extension: string | null;
}

export interface FileContentResult {
  path: string;
  content: string;
  line_ending: string;
  is_binary: boolean;
  size: number;
}

export interface GitRepoInfo {
  is_repo: boolean;
  branch: string | null;
  ahead: number;
  behind: number;
  statuses: Record<string, string>;
  changed_count: number;
}

export interface InterpreterMetadata {
  executable: string | undefined;
  path: string | undefined;
  version: string | undefined;
}

export async function getInitialWorkspace(): Promise<string> {
  if (isAndroid()) return "";
  return invoke<string>("get_initial_workspace");
}

export async function pickFolderDialog(): Promise<string | null> {
  if (isAndroid()) {
    (window as any).pyreSaf.pickFolder();
    return null;
  }
  return invoke<string | null>("pick_folder_dialog");
}

export async function readFileContent(filePath: string): Promise<FileContentResult> {
  if (isAndroid()) {
    const content = (window as any).pyreSaf.readFile(filePath);
    return {
      path: filePath,
      content,
      line_ending: "LF",
      is_binary: false,
      size: new TextEncoder().encode(content).length,
    };
  }
  return invoke<FileContentResult>("read_file_content", { filePath });
}

export async function writeFileContent(filePath: string, content: string): Promise<void> {
  if (isAndroid()) {
    (window as any).pyreSaf.writeFile(filePath, content);
    return;
  }
  return invoke("write_file_content", { filePath, content });
}

export async function listProjectFiles(
  rootPath: string,
  maxFiles?: number
): Promise<FileEntry[]> {
  if (isAndroid()) {
    const json = (window as any).pyreSaf.listDirectory(rootPath);
    const entries = JSON.parse(json);
    return entries.map((e: any) => ({
      name: e.name,
      path: e.path,
      relative_path: e.name,
      extension: e.extension,
    }));
  }
  return invoke<FileEntry[]>("list_project_files", { rootPath, maxFiles });
}

export async function getGitStatus(rootPath: string): Promise<GitRepoInfo> {
  if (isAndroid()) {
    return { is_repo: false, branch: null, ahead: 0, behind: 0, statuses: {}, changed_count: 0 };
  }
  return invoke<GitRepoInfo>("get_git_status", { rootPath });
}

export async function testPyEngine(): Promise<InterpreterMetadata[]> {
  if (isAndroid()) return [];
  return invoke<InterpreterMetadata[]>("test_pyre_engine");
}

export async function runPythonScriptCommand(
  pythonPath: string,
  scriptPath: string
): Promise<number> {
  if (isAndroid()) {
    throw new Error("Python execution not yet supported on Android");
  }
  return invoke<number>("run_python_script_command", { pythonPath, scriptPath });
}

export async function stopPythonScriptCommand(pid: number): Promise<void> {
  if (isAndroid()) return;
  return invoke("stop_python_script_command", { pid });
}

export async function sendPythonInputCommand(
  pid: number,
  input: string
): Promise<void> {
  if (isAndroid()) return;
  return invoke("send_python_input_command", { pid, input });
}

export async function createFileOrDir(targetPath: string, isDir: boolean): Promise<void> {
  if (isAndroid()) {
    const lastSlash = targetPath.lastIndexOf("/");
    const dir = lastSlash >= 0 ? targetPath.substring(0, lastSlash) : "";
    const name = lastSlash >= 0 ? targetPath.substring(lastSlash + 1) : targetPath;
    if (isDir) {
      (window as any).pyreSaf.createDirectory(dir, name);
    } else {
      (window as any).pyreSaf.createFile(dir, name);
    }
    return;
  }
  return invoke("create_file_or_dir", { target_path: targetPath, is_dir: isDir });
}

export async function deletePath(targetPath: string): Promise<void> {
  if (isAndroid()) {
    (window as any).pyreSaf.deletePath(targetPath);
    return;
  }
  return invoke("delete_path", { target_path: targetPath });
}
