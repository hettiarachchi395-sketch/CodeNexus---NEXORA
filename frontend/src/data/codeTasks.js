// Code that "Load example" puts in the editor.
export const PYTHON_EXAMPLE = `print("Hello NEXORA!")
for i in range(1, 6):
    print("Lesson", i)
`;

// Each task has one or more tests. A test gives the program some input
// and says exactly what the program must print.
export const CODE_TASKS = [
  {
    id: "count-to-10",
    title: "Count to 10",
    text: "Use a loop to print the numbers 1 to 10, one on each line.",
    tests: [{ input: "", expected: "1\n2\n3\n4\n5\n6\n7\n8\n9\n10" }],
  },
  {
    id: "sum-to-10",
    title: "Sum of 1 to 10",
    text: "Add the numbers 1 to 10 and print only the total.",
    tests: [{ input: "", expected: "55" }],
  },
  {
    id: "say-hello",
    title: "Say hello",
    text: "Read a name with input() and print Hello, then the name. For Sara, print: Hello Sara",
    tests: [
      { input: "Sara", expected: "Hello Sara" },
      { input: "Nimal", expected: "Hello Nimal" },
    ],
  },
  {
    id: "even-or-odd",
    title: "Even or odd",
    text: "Read a whole number with input(). Print Even if it is even, or Odd if it is odd.",
    tests: [
      { input: "4", expected: "Even" },
      { input: "7", expected: "Odd" },
      { input: "0", expected: "Even" },
    ],
  },
];
