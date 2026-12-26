import type { ModuleOf, ModuleType } from "@/lib/lesson/modules";

export interface EditorProps<Type extends ModuleType> {
  data: ModuleOf<Type>;
  onChange: (data: ModuleOf<Type>) => void;
}
