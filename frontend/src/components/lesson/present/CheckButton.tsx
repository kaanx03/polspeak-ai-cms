interface CheckButtonProps {
  checked: boolean;
  hideLabel: string;
  onToggle: () => void;
}

export default function CheckButton({ checked, hideLabel, onToggle }: CheckButtonProps) {
  return (
    <button
      type="button"
      onClick={onToggle}
      className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-sm font-medium transition-colors"
    >
      {checked ? hideLabel : "Check Answers"}
    </button>
  );
}
